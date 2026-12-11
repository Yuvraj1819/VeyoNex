import {
  MapContainer,
  TileLayer,
  Marker,
  Popup
} from "react-leaflet";

import "leaflet/dist/leaflet.css";

export default function VehicleMap({
  latitude,
  longitude
}) {

  if (
    latitude === undefined ||
    longitude === undefined ||
    latitude === null ||
    longitude === null
  ) {
    return (
      <div className="card">
        <h3>Vehicle Location</h3>
        <p>Waiting for GPS data...</p>
      </div>
    );
  }

  return (
    <div className="card">

      <h3>Vehicle Live Location</h3>

      <MapContainer
        center={[latitude, longitude]}
        zoom={15}
        style={{
          height: "400px",
          width: "100%"
        }}
      >
        <TileLayer
          attribution="&copy; OpenStreetMap contributors"
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />

        <Marker position={[latitude, longitude]}>
          <Popup>
            Vehicle 101
          </Popup>
        </Marker>

      </MapContainer>

    </div>
  );
}