type SearchRequest = {
  latitude: number;
  longitude: number;
  radiusMeters: number;
  maxResults: number;
};

type GeoapifyPlacesResponse = { features?: unknown };

type VetClinic = {
  placeId: string;
  name: string;
  address: string;
  latitude: number;
  longitude: number;
  distanceMeters: number;
};
export function normalizeClinics(
  response: GeoapifyPlacesResponse,
  request: SearchRequest,
): VetClinic[] {
  if (!Array.isArray(response.features)) {
    return [];
  }

  return response.features
    .map((feature) =>
      normalizeClinic(
        feature,
        request.latitude,
        request.longitude,
      )
    )
    .filter(
      (clinic): clinic is VetClinic => clinic !== null,
    )
    .sort(
      (left, right) =>
        left.distanceMeters -
        right.distanceMeters,
    )
    .slice(0, request.maxResults);
}

function normalizeClinic(
  value: unknown,
  originLatitude: number,
  originLongitude: number,
): VetClinic | null {
  if (!isRecord(value)) {
    return null;
  }

  const properties = isRecord(value.properties) ? value.properties : null;
  const geometry = isRecord(value.geometry) ? value.geometry : null;
  if (!properties || !geometry || !Array.isArray(geometry.coordinates)) {
    return null;
  }

  const placeId = typeof properties.place_id === "string"
    ? properties.place_id.trim()
    : "";
  const name = typeof properties.name === "string"
    ? properties.name.trim()
    : "";
  const address = typeof properties.formatted === "string"
    ? properties.formatted.trim()
    : "";
  const longitude = readFiniteNumber(geometry.coordinates[0]);
  const latitude = readFiniteNumber(geometry.coordinates[1]);

  if (
    !placeId ||
    !name ||
    latitude === null ||
    longitude === null ||
    latitude < -90 || latitude > 90 ||
    longitude < -180 || longitude > 180
  ) {
    return null;
  }

  return {
    placeId,
    name,
    address,
    latitude,
    longitude,
    distanceMeters: calculateDistanceMeters(
      originLatitude,
      originLongitude,
      latitude,
      longitude,
    ),
  };
}

function calculateDistanceMeters(
  startLatitude: number,
  startLongitude: number,
  endLatitude: number,
  endLongitude: number,
): number {
  const earthRadiusMeters = 6_371_000;

  const latitudeDelta = degreesToRadians(
    endLatitude - startLatitude,
  );

  const longitudeDelta = degreesToRadians(
    endLongitude - startLongitude,
  );

  const startLatitudeRadians = degreesToRadians(startLatitude);

  const endLatitudeRadians = degreesToRadians(endLatitude);

  const haversine = Math.sin(latitudeDelta / 2) ** 2 +
    Math.cos(startLatitudeRadians) *
      Math.cos(endLatitudeRadians) *
      Math.sin(longitudeDelta / 2) ** 2;

  const centralAngle = 2 * Math.atan2(
    Math.sqrt(haversine),
    Math.sqrt(1 - haversine),
  );

  return Math.round(
    earthRadiusMeters * centralAngle,
  );
}

function degreesToRadians(
  value: number,
): number {
  return value * Math.PI / 180;
}

function readFiniteNumber(
  value: unknown,
): number | null {
  return (
      typeof value === "number" &&
      Number.isFinite(value)
    )
    ? value
    : null;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
