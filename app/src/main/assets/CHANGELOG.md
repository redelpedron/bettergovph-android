# Changelog

Each release's notes are its section below. The release workflow publishes
the section as the GitHub release notes, and the app shows it once as
"What's new" after updating.

## 1.4.1

- **Public audits**, from the menu, Home and Transparency: what the Commission on Audit said about each city, municipality and province from 2002 to 2025, and each national department from 1997. Search a town or pick a department to see its audit opinion in plain words, assets, revenue and spending, COA's findings with amounts and report pages, and every year at a glance; tap a year to read it. Opened pages stay readable offline. Data from BetterGov.PH Public Audits (audits.bettergov.ph), credited on every page.
- **Offline, quietly**: a slim strip under the header says "You're offline. Showing saved info." only while you are offline, and the "Works offline" tags are gone. Built-in pages open without a spinner; exchange rates, weather and news show their last copy with "Updated 2 hours ago"; anything that needs a connection loads by itself when you are back online.
- More from BetterGov lists the dynasty tracker first, above the longer visualizations list.
- **About** is about this app: "Report a bug" opens a bug report on the app's GitHub with your app and Android versions filled in, Contact goes to its issues page, About BetterGov.PH links the project's mission, and a new **Terms and privacy** page says in plain words that the app collects no personal data, where its data comes from and under which licenses, and that it comes without warranty.
- **Government at a glance** and **Salary grades** in the Government tab, as on bettergov.ph: how the three branches, the constitutional commissions and local government fit together, with links into the directory; and the DBM salary schedule, each grade with example positions and its eight steps. Both work offline.
- **Government websites**: the official sites and emails of over 700 agencies, bureaus, state universities and posts abroad, searchable and filtered by type, offline.
- **Essential phrases** in Travel and visa: greetings, directions, food, shopping and emergencies in Tagalog and Bisaya, with Chinese, Korean, Japanese or Arabic alongside, by topic and offline.
- News links the **Official Gazette** (laws, executive orders and proclamations), as bettergov.ph does beside the news.
- **Closer to the BetterGov.PH design guide**: the blue band is one flat navy, labels and section strips are set in the guide's mono capitals, cards and fields have square corners, and search boxes show example searches like "Try: passport renewal, SSS, 911".

## 1.4.0

- **Charts**, from the menu and Home: the enacted national budget year by year, the 2027 proposal's biggest increases and cuts by department, and its largest departments. Drawn in the app from People's Budget data, credited under each chart; tap a year to read its amount, and TalkBack reads every value.
- **More from BetterGov**: other BetterGov.ph sites in one list, from Home, the menu and Transparency. It has the visualizations (multi-purpose buildings, roads and bridges, farm-to-market roads, flood control, connectivity, PhilGEPS) and the dynasty tracker. Each opens on the site in an in-app browser tab.
- Dark theme: search boxes on the blue band stand out with a lighter navy and a light edge, and the LITE badge is easier to read.
- Home: long names like "Citizenship and ID" wrap instead of being cut off.
- **Search works offline**: hotlines (with call buttons), offices and officials, guides and holidays show as you type, before the online results. Your last eight searches are kept as one-tap pills, with Clear recent.
- **Saved**: star a hotline, or Save an office or guide; Home lists them under the emergency numbers, and a saved hotline calls in one tap.
- **Shortcuts**: long-press the app icon for Call 911, your starred hotlines, Hotlines, Search and Holidays. A Hotlines tile can be added to Quick Settings.
- Pull down to refresh exchange rates, weather and news.
- **Back goes back one step**: the header arrow and the phone's Back return to the page you came from, and lists keep their place when you come back.
- Home opens with the emergency numbers on the first screen. Projects says how many of the total it is showing.
- Dark theme: the holiday panel, status colors and small notes are easier to read.
- One look everywhere: the same links, call and email chips, cards and loading rows on every page, and the menu button sits at the right edge on every page.
- Behind the scenes: the screenshots on the download page are now taken from the app itself, and builds for testing are made only on request, so every release is checked by the full test suite first.

## 1.3.1

- **Update check fixed**: when GitHub's API turns the check away (it allows 60 checks an hour per network address, which phones on the same mobile network share), the app now asks the release page instead, so updates are still found. When a check does fail, About says why: no connection, GitHub's limit, or an error.
- **Accessibility**: text and links meet WCAG AA contrast in light and dark; section titles are headings for TalkBack; small links, filters and the search clear button have full-size touch targets; call buttons say "Call 911" instead of the bare number; strips, search boxes and the header grow with large text instead of cutting it off.
- **Bigger official photos**: the head of an office shows a large portrait and everyone else a medium one, instead of a small thumbnail.
- Dialogs use plain labels: Close, Not now, View source.

## 1.3.0

- The app is now called **BetterGov.PH Lite**, with the dot, after the site its data comes from.
- **Home, closer to bettergov.ph**: "Most requested this week" with the passport guide up front, NBI and SSS cards and an "also trending" list (guides open right on Home); the next four holidays in a blue calendar panel; and **BetterGov.ph in numbers**, with services, guides, the latest enacted budget, flood control projects and their cost, contractors, hotlines and the government directory, each opening its section.
- **Dark theme**: choose Same as phone, Light or Dark from the menu (Theme). Dark keeps the blue band and blue section headers on a deep navy page, with the site's white logo in the header. Light stays the default.
- **Faces in the directory**: the President and Vice President show their official portraits from bettergov.ph. Other officials, House members and party-list representatives show a Wikimedia Commons photo when the app finds a sure match, framed on the face so full-body shots still work; otherwise their initials. Tap a photo to see it whole with its author and license.
- **News articles read better**: proper paragraphs with space between them, a stronger first paragraph, headings, quotes with a blue rule, and bulleted and numbered lists.
- **About**: "Check for updates" is now a pill on the blue band beside the app's name, and shows the check's progress.
- Section strips right under the blue band now touch it on every page, with no white gap.
- **AI disclosure**: the About page and the README now say plainly that this app is built with help from AI (Claude), under the maintainer's direction and review.

## 1.2.0

- **People's Budget**: a new screen (menu, Home and Transparency) for budget.bettergov.ph, with where the 2027 budget is now, and **We are not ignorant**: every inserted and adjusted project in the 2027 House budget bill in one list you can search and filter by kind and program. The list is kept for offline reading.
- **Enacted budgets 2020–2026** in People's Budget: the national total by year, every department's share, and each department's agencies, expense classes and programs, with a search across all programs.
- **National Expenditure Program 2027** in People's Budget: the proposal against this year's budget, with the biggest increases and cuts, departments, expense classes, regions, funds and programs, and each department's detail.
- **House bill 2027** in People's Budget: House Bill 10858 against the NEP for DPWH, farm-to-market roads, health facilities and irrigation, with what was added, dropped, raised or cut, every project searchable with links to its NEP and House bill pages, and DPWH money by congressional district. The site's disclaimers are shown with the data.
- **Budget hearings** in People's Budget: the House appropriations hearings, each with its topics, positions, outcomes and who said what, linked to the moment in the video.
- **One look everywhere**: every screen now opens with the blue band, with its search and filters on it, over white sections. Home drops its headline and keeps one search box. Detail pages get the band too, it always scrolls away with the page (no page pins it any more), and pages keep it while they load. Section headers are blue strips on every page, and the BetterGov.PH logo in the header is bigger.
- **New Home look**: a blue welcome band like bettergov.ph's, with the search box, quick searches and popular services, above white sections for hotlines, holidays, news and projects.
- **Smoother and steadier**: large project searches and the built-in bettergov.ph data now load in the background, so screens no longer stall while they open, and an unexpected error shows a retry instead of closing the app.
- Opening many contractors or news articles no longer builds up memory.
- Links open only when they are web pages, calls, texts or e-mail.
- Updates: Android's install prompt now appears even if you switched apps during the download, and downloaded update files are cleaned up.
- **Projects**: when a filter matches more projects than the totals were counted from, the card says so, and a page of projects that fails to load can be retried.

## 1.1.1

- **Lighter look**: the app now follows bettergov.ph's own light colors, with a white header and the full-color BetterGov.PH wordmark. It no longer switches to a dark theme.
- The status and navigation bars are light to match.

## 1.0.0

First release of BetterGovPH lite.

- **Home**: emergency hotlines, the next holiday, latest news, popular services and flood control totals at a glance, each leading to its full section.
- **Services**: government services by category, with step-by-step guides that work offline.
- **Hotlines**: emergency and government hotlines, built in and available offline.
- **Government**: the full directory (executive, departments, Senate, House, courts, constitutional bodies, embassies, local governments), offline.
- **Projects**: flood control projects with the six bettergov.ph filters, totals, charts and a contractors view.
- **Search** across bettergov.ph, from the search icon on top.
- In the menu: News, Holidays, The Philippines (about, history, regions, culture), Travel and visa, Transparency, exchange rates and weather.
- Updates: the app tells you when a new version is out and installs it.
