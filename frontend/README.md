# Elker website and project report

The [project report](http://127.0.0.1:5173/#report) explains each customer action.
The [customer view](http://127.0.0.1:5173/#catalog) hides the explanations.
Both use the Spring Boot catalog and accounts through Vite's local `/api` proxy.
The [design preview](http://127.0.0.1:5173/#preview) runs independently with 12 sample products.
Its favorites and rental list stay in the browser. No screen sends bookings.

## Run locally

Start PostgreSQL and Spring Boot on port 8080 using the [project guide](../README.md#run-locally).
Use Node.js 24 and npm. From the project root in PowerShell, run

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Open the local address printed by Vite, usually [127.0.0.1:5173](http://127.0.0.1:5173/).
On later runs, you can skip `npm.cmd ci` if the dependencies have not changed.
Press Ctrl+C in the terminal to stop the server.

## Try it

1. Select **Speakers** and open an item. Compare the price with the explanation.
2. Select **Customer account** and **Check guest access**. This sends a request without a login cookie.
3. If you want to test registration, use a dedicated demonstration address. **Create account** saves a customer in the local database. Sign in to show the profile and sign out when done.
4. Choose **Print / PDF** for a summary without any customer fields. The 54 checks are a dated snapshot from the seven Maven test reports on 29 December 2026.
5. Open **Design preview** for the separate sample rental list and event suggestions.

Run `npm.cmd test` for the catalog tests and `npm.cmd run build` for type checks
and a local build. The sample products are in `src/catalog.ts`.

## Preview images

The concert photos come from Unsplash
([stage](https://images.unsplash.com/photo-1514525253161-7a46d19cd819),
[crowd](https://images.unsplash.com/photo-1506157786151-b8491531f063),
[lights](https://images.unsplash.com/photo-1459749411175-04bf5292ceea)).
The numbered product images are [Thomann catalog thumbnails](https://thumbs.static-thomann.de/thumb/padthumb600x600/pics/prod/412319.jpg).
Each filename matches the source item number.
Replace these preview assets with Elker's own or licensed images before publishing.
