"""Serve one verified APK on the Mac's LAN for a short time."""
import ipaddress
import secrets
import shutil
import subprocess
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

APK = Path(__file__).with_name("Sportzzz-debug.apk")
ROUTE = "/" + secrets.token_urlsafe(12) + "/Sportzzz.apk"


def lan_address():
    for line in subprocess.check_output(["ifconfig"], text=True).splitlines():
        fields = line.split()
        if fields[:1] == ["inet"] and "broadcast" in fields:
            ip = ipaddress.IPv4Address(fields[1])
            if ip.is_private and not ip.is_loopback and not ip.is_link_local:
                return str(ip)
    raise SystemExit("Connect your Mac to Wi-Fi and try again.")


class Download(BaseHTTPRequestHandler):
    def do_HEAD(self):
        if self.path != ROUTE:
            self.send_error(404)
            return False
        self.send_response(200)
        self.send_header("Content-Type", "application/vnd.android.package-archive")
        self.send_header("Content-Disposition", 'attachment; filename="Sportzzz.apk"')
        self.send_header("Content-Length", str(APK.stat().st_size))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        return True

    def do_GET(self):
        if self.do_HEAD():
            with APK.open("rb") as source:
                shutil.copyfileobj(source, self.wfile)


if __name__ == "__main__":
    host = lan_address()
    with ThreadingHTTPServer((host, 0), Download) as server:
        print("On the same Wi-Fi, open this link on your Android phone:")
        print(f"http://{host}:{server.server_port}{ROUTE}", flush=True)
        print("Keep this window open. Sharing stops in 15 minutes or with Ctrl+C.")
        server.timeout = 1
        end = time.monotonic() + 900
        try:
            while time.monotonic() < end:
                server.handle_request()
        except KeyboardInterrupt:
            pass
