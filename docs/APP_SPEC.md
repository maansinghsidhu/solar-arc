# SolarArc (`io.appfactory.solararc`) — Product & Engineering Spec

- **Slug**: `solar-arc`
- **Cluster**: Photography, Outdoor & Celestial Utilities
- **Tagline**: 100% offline sun, moon & golden-hour ephemeris, live compass arc & shadow calculator.
- **Primary ASO Keyword**: `golden hour calculator offline`
- **Secondary ASO Keywords**: `sun path tracker compass android`, `blue hour photography planner no subscription`, `moon phase azimuth ephemeris offline`, `shadow length solar angle calculator`

## Design Archetype & Visual Identity
Celestial Observatory & Brass Astrolabe — deep midnight indigo (#0B1020) / parchment star-chart (#FBF8F1) surfaces, molten solar gold (#F59E0B), twilight coral (#FB7185) & lunar silver (#94A3B8), Space Grotesk display + tabular coordinates, custom orbital sun-arc Canvas, and gyro-linked azimuth ticks.

## Native Android Superpower
Glance Widget ('Next Golden & Blue Hour Countdown' with live sun-arc progress) + App Shortcuts ('Golden Hour Today', 'Sun Compass', 'Shadow Calc').

## Core Hardware / Algorithmic Engine
100% offline Jean Meeus / NOAA solar & lunar ephemeris math engine (sunrise, sunset, civil/nautical/astronomical twilight, golden/blue hour, solar noon, azimuth, elevation, moon illumination & rise/set for any date 1900-2100) + Rotation Vector / Magnetometer live compass + CameraX AR sky-arc overlay.

## Free Tier Features (Generous, 100% Offline, Zero Ads)
- 100% offline Sun & Moon Ephemeris for any date and GPS or manually saved coordinates (zero internet needed)
- Golden Hour, Blue Hour, Solar Noon, and Civil/Nautical/Astronomical Twilight timeline cards
- Interactive 2D Sun & Moon Azimuth/Elevation Compass Dial with live time-scrub slider
- Bundled offline database of 500+ major world cities plus custom coordinate pins
- Glance Home Screen Widget showing live countdown to the next Golden or Blue Hour

## Pro Tier Features (Local `Free <-> Pro Preview` Toggle via `EntitlementRepository`)
- Live Camera AR Sun-Path & Horizon Overlay (CameraX + sensor fusion projecting exact hourly sun arc across real buildings/landscapes)
- Precision Shadow-Length & Solar-Panel Tilt Optimizer (enter object height to simulate shadow direction & length across seasons)
- Multi-Location Shoot & Sun-Alignment Planner (find exact dates when sun/moon aligns with a target bearing) + .ICS calendar export
- Custom Golden-Hour / Moonrise Notification Rules with configurable lead times

## Required Maestro E2E Flows
- `.maestro/launch-and-ephemeris-scrub.yaml`
- `.maestro/compass-and-saved-locations.yaml`
- `.maestro/pro-preview-and-shadow-calc.yaml`
