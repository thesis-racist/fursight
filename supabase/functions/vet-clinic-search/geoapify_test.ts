import { normalizeClinics } from "./geoapify.ts";

Deno.test("maps Geoapify veterinary features and sorts by distance", () => {
  const clinics = normalizeClinics({
    features: [
      {
        properties: {
          place_id: "far",
          name: "Far Veterinary Clinic",
          formatted: "Manila, Philippines",
        },
        geometry: { type: "Point", coordinates: [121.01, 14.6] },
      },
      {
        properties: {
          place_id: "near",
          name: "Nearby Vet",
          formatted: "Sampaloc, Manila, Philippines",
        },
        geometry: { type: "Point", coordinates: [121.001, 14.6] },
      },
    ],
  }, { latitude: 14.6, longitude: 121.0, radiusMeters: 5_000, maxResults: 20 });

  if (
    clinics.length !== 2 || clinics[0].placeId !== "near" ||
    clinics[0].address !== "Sampaloc, Manila, Philippines" ||
    clinics[0].distanceMeters >= clinics[1].distanceMeters
  ) {
    throw new Error("Geoapify clinics were not mapped and sorted correctly");
  }
});

Deno.test("discards unnamed or malformed places and respects the result limit", () => {
  const clinics = normalizeClinics({
    features: [
      {
        properties: { place_id: "bad", name: "" },
        geometry: { coordinates: [121, 14.6] },
      },
      {
        properties: { place_id: "invalid", name: "Vet" },
        geometry: { coordinates: [500, 14.6] },
      },
      {
        properties: { place_id: "good", name: "Vet One" },
        geometry: { coordinates: [121, 14.6] },
      },
      {
        properties: { place_id: "second", name: "Vet Two" },
        geometry: { coordinates: [121.001, 14.6] },
      },
    ],
  }, { latitude: 14.6, longitude: 121.0, radiusMeters: 5_000, maxResults: 1 });

  if (clinics.length !== 1 || clinics[0].placeId !== "good") {
    throw new Error(
      "Invalid places or result limit were not handled correctly",
    );
  }
});
