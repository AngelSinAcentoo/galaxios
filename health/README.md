# Galaxios Health

Samsung's health sensors on the watch: heart rate, blood oxygen, skin temperature, stress and heart rate variability, and body composition. Galaxios sends the readings to the iPhone, which saves them in Health, and the iPhone can start a measurement on the watch.

It is a watch app of its own because it uses Samsung's [Health Sensor SDK](https://developer.samsung.com/health/sensor/overview.html), and Samsung lets only its partners distribute apps built with it. So it isn't on the releases page: you build it yourself, for your own watch. Galaxios keeps updating as usual, and opens it from its home screen (Measure).

## Build it

1. Download the SDK from Samsung's page above and agree to its licence.
2. Put `libs/samsung-health-sensor-api-<version>.aar` from the zip here as `health/libs/samsung-health-sensor-api.aar`. The folder is ignored by git: don't publish it.
3. Run `build.ps1`. With the SDK in place it builds `health/build/outputs/apk/release/health-release.apk` too, signed with the same key as Galaxios, and `install-watch.ps1` installs it.

## Turn on Health Platform's developer mode

Without Samsung's approval, its sensor service talks only to apps on a watch in developer mode. On the watch, open **Settings > Apps > Health Platform** (or **Health Sensor Service**), and tap the title at the top quickly about ten times, until **[Dev mode]** shows under it. Newer versions show a Developer mode switch instead.

## Notes

- Stress is Galaxios's own estimate from heart rate variability (RMSSD over a minute at rest). Samsung's stress score stays inside Samsung Health.
- Apple Health gets heart rate, blood oxygen, HRV (SDNN), body fat and lean body mass. It has no place for skin temperature, which stays in Galaxios.
- Body composition needs your height, weight, sex and age, which the iPhone reads from Health.
- For fitness and wellness, not for medical use.
