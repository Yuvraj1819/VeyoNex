import {
  MapContainer,
  TileLayer,
  Marker,
  Popup,
  Tooltip
} from "react-leaflet";

import L from "leaflet";

import carMarker from "../assets/car-marker.png";

export default function FleetMap({
  vehicles
}) {

  const vehicleIcon = L.icon({
    iconUrl: carMarker,
    iconSize: [40, 20],
    iconAnchor: [20, 20],
    popupAnchor: [0, -20]
  });

  return (
    <MapContainer
      center={[
        18.5204,
        73.8567
      ]}
      zoom={12}
      style={{
        height: "350px",
        width: "100%",
        borderRadius: "12px"
      }}
    >
      <TileLayer
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
      />

      {vehicles.map((vehicle) => (

        <Marker
          key={vehicle.vehicleId}
          position={[
            vehicle.latitude,
            vehicle.longitude
          ]}
          icon={vehicleIcon}
        >

          <Tooltip
            permanent
            direction="top"
            offset={[0, -20]}
          >
            Vehicle {vehicle.vehicleId}
          </Tooltip>

          <Popup>

            <strong>
              Vehicle {vehicle.vehicleId}
            </strong>

            <br />

            Speed: {vehicle.speed} km/h

            <br />

            Fuel: {vehicle.fuelLevel} %

            <br />

            RPM: {vehicle.rpm}

            <br />

            Temperature: {vehicle.engineTemp} °C

          </Popup>

        </Marker>

      ))}

    </MapContainer>
  );
}