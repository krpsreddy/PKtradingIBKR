# Mobile — Home server (ZeroTier)

When Tailscale does not work on a device, use **Home** in the app backend dropdown.

## Recommended: ZeroTier IP (no router port-forward)

All devices on the same ZeroTier network can reach the Windows server directly:

| Device | ZeroTier IP |
|--------|-------------|
| Windows (trading server) | **10.68.74.16** |
| Mac | 10.68.74.119 |
| iPhone | 10.68.74.106 |

**Home URL in app (default):** `http://10.68.74.16:8180`

Test from iPhone Safari:

`http://10.68.74.16:8180/api/live-trader/live-scan?limit=1`

Requirements on Windows server:

1. ZeroTier running and **Authorized** in my.zerotier.com
2. Backend on **8180** (`Start-PK-Trading.bat`)
3. **Windows Firewall** — run `Open-Firewall-8180.bat` as Administrator (in production folder)
4. Test ZT URL from **Mac or iPhone**, not from Windows browser to `10.68.74.16` (often fails on the server PC itself)

### Windows checks (PowerShell on server)

```powershell
# Backend listening on all interfaces?
netstat -an | findstr :8180

# Local OK?
Invoke-RestMethod http://localhost:8180/api/live-trader/live-scan?limit=1

# LAN OK?
Invoke-RestMethod http://192.168.2.17:8180/api/live-trader/live-scan?limit=1
```

### Mac checks (ZeroTier ON, connected)

```bash
ping -c 3 10.68.74.16
curl -sS "http://10.68.74.16:8180/api/live-trader/live-scan?limit=1"
```

## LAN (same Wi‑Fi, no VPN)

**Local** mode: `http://192.168.2.17:8180` (laptop LAN IP from `ipconfig`)

## Legacy: public IP + port forward (optional)

`http://76.64.141.94:21238` only works if the router forwards **21238 → 192.168.2.17:8180**.
If LAN works but this URL does not, use ZeroTier IP above instead.

Override at build time:

```bash
ZEROTIER_API_BASE=http://10.68.74.16:8180 ./build-mobile-apk.sh
```

Or in repo `mobile.env`:

```bash
ZEROTIER_API_BASE=http://10.68.74.16:8180
LOCAL_API_BASE=http://192.168.2.17:8180
```

## In-app switch

PK Live Trader app bar: **Local** | **Tailscale** | **Home**

- **Local** — LAN `192.168.2.17:8180`
- **Tailscale** — `100.88.194.48:8180` (default)
- **Home** — ZeroTier `10.68.74.16:8180`

Choice is saved on the phone; rebuild only when the server ZT IP changes.
