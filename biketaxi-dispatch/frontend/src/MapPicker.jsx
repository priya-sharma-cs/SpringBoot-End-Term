import { MapContainer, Marker, TileLayer, useMapEvents } from "react-leaflet";

function MapClick({ onPick }) {
  useMapEvents({
    click(event) {
      onPick(event.latlng);
    }
  });
  return null;
}

export default function MapPicker({ pickup, destination, selection, onPick }) {
  const center = pickup || [12.9716, 77.5946];
  return (
    <div className="map-frame">
      <MapContainer center={center} zoom={12} scrollWheelZoom className="h-full w-full">
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        <MapClick onPick={onPick} />
        {pickup && <Marker position={pickup} />}
        {destination && <Marker position={destination} />}
      </MapContainer>
      <div className="map-hint">{selection ? `Click the map to set ${selection}` : "Choose a point on the map"}</div>
    </div>
  );
}
