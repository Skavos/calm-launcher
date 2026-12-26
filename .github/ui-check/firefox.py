"""Temporary: see .github/workflows/firefox-check.yml

The live Siebenschläfer has no "An Calm geben" yet. In the emulator's own browser cache its page is replaced by
one big link, so that everything else is real: https, the installed web app, its window, Calm.
"""
import base64
import subprocess
import sys
import time
from datetime import datetime, timedelta, timezone
from pathlib import Path

HERE = Path(__file__).parent
OUT = Path("firefox-out")
PKG = "io.github.skavos.calmlauncher"
PAGE = "https://skavos.github.io/siebenschlaefer/"
LINK = "calm://zeiten?licht=22:45&auf=06:45&frei=6,7&licht_frei=23:45&auf_frei=07:45"

REPLACE = """
const [link, done] = arguments;
(async () => {
  await navigator.serviceWorker.ready;
  const base = new URL('./', location.href).href;
  const page = await (await fetch(base + 'index.html')).text();
  const big = `<a href="${link}" style="position:fixed;inset:0;display:grid;place-items:center;background:#cfe8cf;color:#000;font-size:40px">LINK</a>`;
  const plain = page.replace(/<script[^>]*><\\/script>/g, '').replace('</body>', big + '</body>');
  let n = 0;
  for (const name of await caches.keys()) {
    const cache = await caches.open(name);
    for (const req of await cache.keys()) {
      if (req.url.startsWith(base) && new URL(req.url).pathname.endsWith('/index.html')) {
        await cache.put(req, new Response(plain, { headers: { 'content-type': 'text/html' } }));
        n++;
      }
    }
  }
  done(n);
})().catch((e) => done(String(e)));
"""


def sh(*args, timeout=60):
    try:
        return subprocess.run(["adb", *args], capture_output=True, text=True, timeout=timeout).stdout
    except subprocess.TimeoutExpired:
        print("adb timed out:", args)
        return ""


def dump():
    sh("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    sh("pull", "/sdcard/ui.xml", str(OUT / "ui.xml"))


def shot(name):
    png = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=60).stdout
    (OUT / f"{name}.png").write_bytes(png)
    small = subprocess.run(["convert", str(OUT / f"{name}.png"), "-resize", "50%", "png:-"], capture_output=True).stdout
    dump()
    print(f"##### {name}")
    print(subprocess.run([sys.executable, str(HERE / "texts.py"), str(OUT / "ui.xml")], capture_output=True, text=True).stdout)
    print(f"===SHOT {name}===\n{base64.b64encode(small).decode()}\n===END===", flush=True)


def find(text, mode="exact"):
    r = subprocess.run([sys.executable, str(HERE / "find.py"), str(OUT / "ui.xml"), text, mode], capture_output=True, text=True)
    return r.stdout.split() if r.returncode == 0 else None


def tap(*texts, mode="exact", seconds=6):
    """Taps whichever of the texts shows up first."""
    end = time.time() + seconds
    while True:
        dump()
        for t in texts:
            pos = find(t, mode)
            if pos:
                print("tap:", t, pos, flush=True)
                sh("shell", "input", "tap", *pos)
                time.sleep(2)
                return t
        if time.time() > end:
            print("not there:", texts, flush=True)
            return None


def calm_asks(name):
    """After a tap on the link: is Calm's question there, if need be after Firefox's own?"""
    time.sleep(3)
    shot(name + "-after-tap")
    if not find("Übernehmen"):
        tap("Open", "Open in app", "Open app", "Continue", "OK", "Yes")
        time.sleep(3)
        shot(name + "-after-firefox-asked")
    ok = bool(find("Übernehmen"))
    print(f"RESULT {name}: {'Calm asks' if ok else 'Calm did NOT open'}", flush=True)
    return ok


def main():
    from selenium import webdriver
    from selenium.webdriver.firefox.options import Options
    from selenium.webdriver.firefox.service import Service

    OUT.mkdir(exist_ok=True)
    sh("root")
    sh("wait-for-device")
    for a in (["wm", "size", "1080x2340"], ["wm", "density", "450"], ["svc", "power", "stayon", "true"],
              ["input", "keyevent", "KEYCODE_WAKEUP"], ["wm", "dismiss-keyguard"], ["settings", "put", "system", "time_12_24", "24"]):
        sh("shell", *a)
    print(sh("install", "-r", "-g", sys.argv[1], timeout=180), sh("install", "-r", "-g", sys.argv[2], timeout=300))
    sh("shell", "cmd", "role", "add-role-holder", "android.app.role.HOME", PKG, "0")
    time.sleep(3)

    o = Options()
    o.enable_mobile("org.mozilla.firefox", device_serial="emulator-5554")
    # Fixed ports: Selenium passes 0 for the web socket, which geckodriver cannot forward ("number too large").
    service = Service(sys.argv[3], service_args=["--marionette-port", "2828", "--websocket-port", "9222", "--log", "debug"], log_output=str(OUT / "gecko.log"))
    try:
        d = webdriver.Firefox(options=o, service=service)
    except Exception:
        shot("no-session")
        print("\n".join(x[:300] for x in (OUT / "gecko.log").read_text().splitlines()[-60:]))
        raise
    d.set_script_timeout(40)
    try:
        d.get(PAGE)
        time.sleep(4)
        shot("a1-live")
        tap("Continue", "Not now", "Skip", seconds=2)
        print("replaced:", d.execute_async_script(REPLACE, LINK))
        d.get(PAGE)
        time.sleep(3)
        print("page:", d.execute_script("return document.body.innerText"))
        tap("Not now", "Continue", "Allow", seconds=2)
        shot("a2-link")

        print("### A: in a tab")
        sh("shell", "input", "tap", "540", "1500")
        if calm_asks("A"):
            tap("Abbrechen")
        shot("a3-back")

        print("### B: Firefox pins the web app, Calm asks")
        tap("More options", "Menu", "Main menu")
        shot("b1-menu")
        if not tap("Add app to Home screen", "Add to Home screen", "Add app to home screen", "Add to home screen", "Install", mode="prefix", seconds=2):
            tap("More", "Tools", "Save", seconds=2)
            shot("b1b-menu")
            tap("Add app to Home screen", "Add to Home screen", "Add app to home screen", "Add to home screen", "Install", mode="prefix", seconds=2)
        shot("b2-add")
        tap("Add", "ADD", "Install", "Add automatically", seconds=2)
        shot("b3-pinned")
        print(sh("shell", "dumpsys shortcut | grep -A3 'ShortcutInfo {' | grep -iE 'mozilla|siebens' | head"))

        print("### C: the morning line finds it and opens its window")
        up = datetime.now(timezone.utc) - timedelta(minutes=30)
        off = up - timedelta(hours=8)
        sh("shell", f"am start -a android.intent.action.VIEW -d 'calm://zeiten?licht={off:%H:%M}&auf={up:%H:%M}'")
        time.sleep(2)
        tap("Übernehmen")
        sh("shell", "input", "keyevent", "KEYCODE_HOME")
        time.sleep(3)
        shot("c1-home")
        print("RESULT C:", "opened by the line" if tap("Letzte Nacht eintragen") else "line NOT there")
        time.sleep(6)
        shot("c2-window")
        print(sh("shell", "dumpsys activity activities | grep -m1 topResumedActivity"))

        print("### D: the link in the window of the web app")
        sh("shell", "input", "tap", "540", "1500")
        if calm_asks("D"):
            tap("Übernehmen")
            time.sleep(1)
            shot("d3-taken-over")
        print(sh("shell", "dumpsys activity activities | grep -m1 topResumedActivity"))
    finally:
        d.quit()
        print(sh("logcat", "-d", "-b", "crash")[-3000:])
        print("end")


main()
