# Bundled fonts

The app bundles three variable font files (two families) as Compose Multiplatform resources, shared by Android and iOS. Both are licensed under the SIL Open Font License 1.1; each licence is kept next to this file.

| Font | Bundled as | Source in `google/fonts` | Licence |
| --- | --- | --- | --- |
| Fraunces | `composeApp/src/commonMain/composeResources/font/fraunces.ttf` | `ofl/fraunces/Fraunces[SOFT,WONK,opsz,wght].ttf` | [`fraunces/OFL.txt`](fraunces/OFL.txt) |
| Fraunces Italic (the wordmark only) | `composeApp/src/commonMain/composeResources/font/fraunces_italic.ttf` | `ofl/fraunces/Fraunces-Italic[SOFT,WONK,opsz,wght].ttf` | [`fraunces/OFL.txt`](fraunces/OFL.txt) |
| Inter | `composeApp/src/commonMain/composeResources/font/inter.ttf` | `ofl/inter/Inter[opsz,wght].ttf` | [`inter/OFL.txt`](inter/OFL.txt) |

Downloaded from https://github.com/google/fonts at commit `4662aa00aa3cbe69de11428b65ead922c2ab9683`. Files were renamed only, because resource names must be lower case; their contents are unchanged (the git blob hashes match upstream). Of the italics, only Fraunces Italic is bundled, for the "Anyversary" wordmark.
