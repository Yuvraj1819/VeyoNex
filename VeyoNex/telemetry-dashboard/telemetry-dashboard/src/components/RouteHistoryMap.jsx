import {
  MapContainer,
  Marker,
  Polyline,
  Popup,
  TileLayer
} from "react-leaflet";

export default function RouteHistoryMap({
  routePoints
}) {

  const validPoints =
    (routePoints || []).filter(
      (point) =>
        Number.isFinite(
          Number(point.latitude)
        ) &&
        Number.isFinite(
          Number(point.longitude)
        )
    );

  if (validPoints.length === 0) {

    return (

      <div className="card">

        <h3>
          Route History
        </h3>

        <p>
          No route history available.
          Start a trip to record GPS points.
        </p>

      </div>
    );
  }

  const positions =
    validPoints.map(
      (point) => [

        Number(point.latitude),

        Number(point.longitude)

      ]
    );

  const startPoint =
    positions[0];

  const endPoint =
    positions[positions.length - 1];

  return (

    <div className="card route-history-card">

      <h3>
        Route History
      </h3>

      <MapContainer
        center={startPoint}
        zoom={14}
        style={{
          width: "100%",
          height: "400px"
        }}
      >

        <TileLayer
          url={
            "https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
          }
        />

        <Polyline
          positions={positions}
          pathOptions={{
            color: "#84cc16",
            weight: 5
          }}
        />

        <Marker position={startPoint}>

          <Popup>
            Trip Start Location
          </Popup>

        </Marker>

        <Marker position={endPoint}>

          <Popup>
            Trip End Location
          </Popup>

        </Marker>

      </MapContainer>

      <div className="route-location-summary">

        <div>

          <span>
            Start Location
          </span>

          <strong>
            {startPoint[0].toFixed(5)},
            {" "}
            {startPoint[1].toFixed(5)}
          </strong>

        </div>

        <div>

          <span>
            End Location
          </span>

          <strong>
            {endPoint[0].toFixed(5)},
            {" "}
            {endPoint[1].toFixed(5)}
          </strong>

        </div>

      </div>

    </div>
  );
}