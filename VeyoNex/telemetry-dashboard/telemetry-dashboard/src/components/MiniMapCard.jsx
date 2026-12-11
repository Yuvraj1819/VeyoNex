import VehicleMap
from "./VehicleMap";

export default function MiniMapCard({
  latitude,
  longitude
}) {

  return (

    <div className="card mini-map-card">

      <h3>
        Vehicle Location
      </h3>

      <VehicleMap
        latitude={latitude}
        longitude={longitude}
      />

    </div>

  );
}