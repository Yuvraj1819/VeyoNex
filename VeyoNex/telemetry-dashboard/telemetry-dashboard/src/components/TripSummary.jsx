export default function TripSummary({ trip }) {

  if (!trip) {
    return (
      <div className="card">
        <h3>Trip Summary</h3>
        <p>No Trip Available</p>
      </div>
    );
  }

  return (
    <div className="card">

      <h3>Trip Summary</h3>

      <p>
        Distance:
        {" "}
        {trip.totalDistance?.toFixed(2)}
        {" "}
        km
      </p>

      <p>
        Average Speed:
        {" "}
        {trip.averageSpeed?.toFixed(2)}
        {" "}
        km/h
      </p>

      <p>
        Max Speed:
        {" "}
        {trip.maxSpeed?.toFixed(2)}
        {" "}
        km/h
      </p>

      <p>
        Duration:
        {" "}
        {trip.tripDurationSeconds}
        {" "}
        sec
      </p>

    </div>
  );
}