# Case Study 2 — WorldLens

Android app built for **Case Study 2: Static Information Display** —
an app that displays static information about famous places and
historical figures with text, images and links to external resources.

![Home](docs/output-home.svg)

## Highlights

- **92 famous places** by country and city — India, France, Japan,
  Egypt, USA, UK, Dubai and many more
- **Real original photos** of every place/statue, embedded in the app
  (no AI/drawn images)
- **Voice Agent** — say only a country or city name
  (e.g. "France", "Hyderabad") and all famous places there are shown
  and spoken back
- **Read aloud** in your preferred language — tap Read aloud, choose
  **Telugu / Hindi / English**, and it reads only in that language
- Attractive first page: real world map, search, featured real-photo
  places, categories and Voice Agent
- Professional inner UI like a big software company product

![Detail screen](docs/output-home.svg)

![Real photos](docs/output-home.svg)

## Problem-statement concepts used

- **TextViews** for titles, descriptions and quick facts
- **ImageViews** for real place photos
- **Linkify** clickable Wikipedia links for external resources
- **Scrolling** when content exceeds the screen size
- **CardView** for content grouping
- **Image scaling** explored — `centerCrop` vs `fitCenter` demo on
  every detail screen

## Extras

- Zoomable world map home with place pins (OpenStreetMap)
- Search with live suggestions, favourites, history
- AI Guide, translator and 12 languages

## Tech

- Kotlin, Android Studio, CardView, TextToSpeech, SpeechRecognizer
- Real photos embedded in `res/drawable-nodpi`

## How to run

1. Open this folder in **Android Studio**.
2. Wait for Gradle sync to finish.
3. Connect an Android phone (USB debugging) or start an emulator.
4. Press **Run**, and allow microphone permission for the Voice Agent.

## Output

| Home | Detail | Real photos |
|---|---|---|
| ![Home](docs/output-home.svg) | ![Detail](docs/output-home.svg) | ![Real photos](docs/output-home.svg) |
