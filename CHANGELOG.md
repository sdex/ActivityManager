## 5.6.1 (28 Dec 2026)
- fix the "Disabled" tag not matching the real state of an activity
- fix apps missing from the list after rebuilding the cache (thanks @ccates83)
- update translations

## 5.6.0 (11 Dec 2026)
- add search for activities across all apps
- distinguish the "Permission" tag with a lock icon and its own color

## 5.5.5 (2 Dec 2026)
- add shortcut widget without the launcher badge
- add icon and background color pickers for shortcut icons
- show "Disabled" and "Permission" tags in the activity list (thanks @BugeStudioTeam)

## 5.5.4 (11 Nov 2026)
- show history in multiple columns on large screens (thanks @Jesse205)
- update history item indicators for set intent fields
- update translations

## 5.5.3 (10 Oct 2026)
- add experimental card layout option for app and activity lists
- update translations

## 5.5.2 (2 Oct 2026)
- add card layouts for app and activity lists on tablets
- fix manifest search bar overlapping the status bar
- update translations

## 5.5.1 (29 Sep 2026)
- add system-wide intent interceptor
- add option to clear and rebuild app cache while preserving pinned apps
- improve manifest parsing
- add Traditional Chinese (zh-TW) translation (thanks @PeterDaveHello)
- update translations

## 5.5.0 (17 Jul 2026)
- use Shizuku to launch non-exported activities
- add extended settings screen
- add option to export intent as shell command
- add launching intents using root

## 5.4.23 (21 May 2026)
- add option to pin applications to the top
- fix inconsistencies and handle edge cases in applications loader

## 5.4.22 (17 May 2026)
- improve handling activities with a custom permission
- add an option to set using root to launch an activity from a shortcut

## 5.4.21 (13 Mar 2026)
- no changes

## 5.4.20 (2 Mar 2026)
- improve parsing disabled apps

## 5.4.19 (28 Feb 2026)
- fix loading apps list after a new installation

## 5.4.18 (19 Feb 2026)
- faster applications list sync
- misc UI tweaks

## 5.4.17 (9 Feb 2026)
- new shortcut screen
- make dialog text selectable

## 5.4.16 (19 Jan 2026)
- increase minimum supported Android SDK to 23
- update Material theme colors
- add an option to invert a shortcut icon colors
- enable Android TV support

## 5.4.15 (1 Oct 2025)
- fix disabled apps filter

## 5.4.14 (25 Sep 2025)
- show activity counters for apps
- count activities for disabled apps
- add Bengali translation (#107)

## 5.4.13 (8 Feb 2025)
- add an option to configure the 'su' binary name #98
- fix bottom sheet dialogs expand/collapse states for landscape orientation
- fix preferences components' color to match the theme
- update translations

## 5.4.12 (1 Feb 2025)
- move app preferences to the dialog
- fix preferences dialog expand/collapse states for landscape orientation
- display number of application

## 5.4.11 (16 Mar 2024)
- @mikropsoft added a Turkish translation

## 5.4.10 (19 Feb 2024)
- update translations

## 5.4.9 (14 Feb 2024)
- update shortcut activity to match the app's style
- add more links to about screen
- update translations

## 5.4.8 (7 Feb 2024)
- avoid duplicates in a shortcut name suggestions
- add filter bottom sheet drag handle
- scroll the list to the top to display new items
- scroll the activities list to the top when toggle non-exported activities visibility
- hide the fast scroll popup when the list is sorted in non-alphabetical order
- handle the case when an application versionName is null
- add an option to create an application shortcut
- update snackbar style

## 5.4.7 (15 Jan 2024)
- Add a new filter menu with sorting options

## 5.4.6 (6 Jan 2024)
- Display applications version

## 5.4.5 (2 Oct 2023)
- Support per-app language preferences on Android 13+

## 5.4.4 (25 Sep 2023)
- Bugfixes

## 5.4.3 (18 Sep 2023)
- Add an option to launch an activity shortcut using root shell [#56](https://github.com/sdex/ActivityManager/issues/56)

## 5.4.2 (6 Sep 2023)
- Fix intent builder screen state reset [#52](https://github.com/sdex/ActivityManager/pull/52) (by [Jesse205](https://github.com/Jesse205))
- Add name suggestions when creating a shortcut [#53](https://github.com/sdex/ActivityManager/pull/53) (by [Jesse205](https://github.com/Jesse205))

## 5.4.1 (29 May 2023)
- Add a new translation - Portuguese, Brazilian (by [m_s_](https://crowdin.com/profile/askz0))

## 5.4.0 (28 Apr 2023)
- Add support for custom icons to intent shortcuts

## 5.3.5 (18 Apr 2023)
- Improve searching in manifest files [#37](https://github.com/sdex/ActivityManager/issues/37) (by [Y-E-P](https://github.com/Y-E-P))

## 5.3.4 (3 Apr 2023)
- Add a new translation - Chinese Simplified (by [Jesse205](https://crowdin.com/profile/Jesse205))
- Fix starting some activities from shortcuts [#32](https://github.com/sdex/ActivityManager/issues/32)

## 5.3.3 (25 Mar 2023)
- Add exporting the manifest file to the local storage

## 5.3.2 (13 Feb 2023)
- Add Spanish translation (kudos to [juanunzu](https://crowdin.com/profile/juanunzu))

## 5.3.1 (7 Feb 2023)
- Add an option to quickly switch the "Show not exported activities" preference from the activities list screen

## 5.3.0 (28 Jan 2023)
- Update [highlightjs](https://highlightjs.org/) to the latest version
- Remove unnecessary storage permissions
- Add show/hide line numbers toggle to manifest viewer
- Add Polish translation (#23)

## 5.2.1 (26 Nov 2022)
- Fix losing search state after dismissing the bottom dialog menu

## 5.2.0 (14 Nov 2022)
- Load activities of disabled apps

## 5.1.1 (23 Oct 2022)
- Make saving intent launch to history optional

## 5.1.0 (7 Oct 2022)
- Load manifest for bundles

## 5.0.0 (16 Sep 2022)
- Material 3
- Select a shortcut icon from the app
- Simplify root usage
- Show disabled apps
- Display an activity label when it's available
- Drop support for Android below 5.0
