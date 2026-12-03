# TV test checklist

Run this on a real Android TV or Google TV before each release. It takes about 30 minutes. Install the
app first ([README](../README.md#install-on-android-tv-or-google-tv)) and keep `adb` connected: some
checks use it.

Record the device first, so results can be compared later:

```bash
adb shell getprop ro.product.model
```

```bash
adb shell getprop ro.build.version.release
```

## 1. First launch, before Usage Access

| Do | Expect |
|---|---|
| Revoke access if you granted it earlier: `adb shell appops set com.yeshandev.bytetelly GET_USAGE_STATS default` | |
| Open ByteTelly from the TV's app list | The banner shows "ByteTelly" in the launcher. App opens on **Dashboard**, dark theme, nothing cut off at the screen edges |
| Look at Download and Upload | Numbers change every second. The graph starts drawing from the right |
| Look at the top bar | Orange **Passive monitoring · limited** |
| Look at the Today tile and below it | Today shows "—" and **Needs Usage Access**. The Usage Access card shows the adb command |

## 2. Granting Usage Access

| Do | Expect |
|---|---|
| Select **Open Usage Access settings** | Either the TV's Usage Access screen opens, or the card says "This TV has no Usage Access screen" |
| If the screen opened: turn ByteTelly on, press Back | The app reloads and shows **Top apps today**. The top bar turns green: **Passive monitoring** |
| If not: run `adb shell appops set com.yeshandev.bytetelly GET_USAGE_STATS allow`, then leave the app and reopen it | Same as above |

Note which of the two paths your TV needed. That tells us how common the missing screen is.

## 3. Numbers are believable

Live speed:

1. Play a 4K video in YouTube for a minute, then come back to ByteTelly.
2. Play it again, and while it plays, open ByteTelly over it (Home → ByteTelly).
3. **Expect:** download speed in the tens of Mbps while streaming, falling close to zero when idle.
   YouTube's **Stats for nerds** shows its own connection speed; the two should be the same order of magnitude.

Per-app totals:

1. Note YouTube's number on the Dashboard or Applications screen.
2. Stream for 10 more minutes, return, and select **Refresh**.
3. **Expect:** YouTube's total has grown, by very roughly 1–2 GB per hour of 4K. It may lag: Android
   records per-app data in 2-hour blocks and saves it periodically. Up to a few minutes' delay is normal.
4. Open YouTube's row. **Expect:** the details page's **Today** matches the list's number, and the chart's
   right-most bar (today) is the tallest or close to it.

## 4. Ethernet (if the TV has a port)

| Do | Expect |
|---|---|
| Switch the TV to Ethernet, open the Dashboard | Live speed still works |
| Look at the Today caption and the Applications screen | "Wi-Fi only · Ethernet not exposed". This is the documented Android limit, not a bug. Traffic over Ethernet does not appear in per-app totals |
| Switch back to Wi-Fi | Nothing crashes. New Wi-Fi traffic appears after a refresh |

## 5. Remote-control navigation

| Do | Expect |
|---|---|
| Move left and right across the tabs | Each tab opens as it gets focus. The focused tab is clearly highlighted |
| Applications: select each period chip, press **Sort** a few times, toggle **System apps** | The list changes only when you select a chip, and starts again from the top |
| Applications: move down the list | The panel on the right follows the focused row: total, download/upload split, share, and a 7-day chart for apps. Android system and Removed apps say they have no daily breakdown |
| Select **90 days**, then open History | Applications covers 90 days. History fits on one screen: Recent (Today, Yesterday, Last 7 days, Last 30 days), Calendar months (This month, Last month), and a 90-day chart split into month bands, each with its total, daily average and a dashed average line. This month's total matches its band's total |
| Scroll to an app far down the list, open it, press Back | You return to the same app, still focused, on the same tab. Same from the Dashboard's top apps |
| History: press Down repeatedly | Every block gets a visible outline and the page scrolls to the end |
| Dashboard: scroll down the app list, then press Up until you reach **Refresh** | Download, Upload and the activity graph are back in view above it |
| Settings: move down the section list | The right side shows each section as it gets focus. On **Usage Access**, Right moves to **Manage** and Left comes back; on other sections Right does nothing |
| From the far-right **System apps** chip on Applications, press Up | Focus lands on **Applications**, not the tab above the chip |
| Scroll down any screen, press Back | Focus moves to the open tab in the top bar |
| Press Back again | **Exit ByteTelly?** appears with Exit focused. Back closes the prompt; Exit closes the app |

Nothing should be reachable only by touch, and focus should never disappear.

## 6. Background behaviour and resources

With the Dashboard open, wait 30 seconds, then:

```bash
adb shell dumpsys meminfo com.yeshandev.bytetelly | grep "TOTAL PSS"
```

Press Home, wait 30 seconds, then:

```bash
adb shell top -b -n 3 -d 5 -p $(adb shell pidof com.yeshandev.bytetelly)
```

**Expect:** in the background, the TIME+ column stays the same across the three samples (no CPU used).
Write down the PSS value; it goes into [performance.md](performance.md).

## 7. Robustness

| Do | Expect |
|---|---|
| Revoke Usage Access while the app is open in the background, then return | The Usage Access card comes back. No crash |
| Unplug the network, then reconnect | Speeds go to zero, then recover. The top bar keeps working |
| Put the TV in standby for a few minutes and wake it | The app resumes and live speed continues |
| Install or uninstall another app, then return to ByteTelly | Names update. Data from a removed app shows under **Removed apps** |

## 8. Crashes

At the end:

```bash
adb logcat -b crash -d
```

**Expect:** nothing from `com.yeshandev.bytetelly`.

## Ready to release when

- Sections 1–8 pass on at least one Android TV or Google TV device.
- Any failure is either fixed or written into the release notes as a known issue.
- The device, Android version and the PSS/CPU numbers are recorded in `performance.md`.
