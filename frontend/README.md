# Elker catalog preview

This React and TypeScript prototype runs on its own. It uses 12 sample products
and four preset event guides. Favorites and the rental list stay in the current
browser. The preview sends no bookings and needs no Spring Boot or PostgreSQL.

## Run locally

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

Select **Help me choose**, pick **Wedding**, then open a speaker and add it to
the rental list. Use **+** to see how the daily estimate changes. Reload the page
and open the rental list again to see the saved quantity.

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
