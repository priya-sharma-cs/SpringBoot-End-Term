import axios from "axios";

const api = axios.create({ baseURL: "http://localhost:8080/api" });
const geocodeCache = new Map();
let geocodeQueue = Promise.resolve();
let lastGeocodeAt = 0;

export async function callApi(request) {
  try {
    const response = await request;
    return response.data;
  } catch (error) {
    const message = error.response?.data?.error || error.response?.data?.message || error.message;
    throw new Error(message);
  }
}

export function searchPlace(query) {
  const key = query.trim().toLowerCase();
  if (!key) return Promise.reject(new Error("Enter a place name first."));
  if (geocodeCache.has(key)) return Promise.resolve(geocodeCache.get(key));

  const lookup = geocodeQueue.then(async () => {
    const wait = Math.max(0, 1000 - (Date.now() - lastGeocodeAt));
    if (wait) await new Promise((resolve) => window.setTimeout(resolve, wait));
    lastGeocodeAt = Date.now();
    const url = new URL("https://nominatim.openstreetmap.org/search");
    url.search = new URLSearchParams({ q: query.trim(), format: "jsonv2", limit: "1" });
    const response = await fetch(url, { headers: { Accept: "application/json" } });
    if (!response.ok) throw new Error(`Location search failed (${response.status}).`);
    const results = await response.json();
    if (!results.length) throw new Error(`No map location found for "${query}".`);
    const result = { latitude: Number(results[0].lat), longitude: Number(results[0].lon) };
    geocodeCache.set(key, result);
    return result;
  });
  geocodeQueue = lookup.catch(() => {});
  return lookup;
}

export default api;
