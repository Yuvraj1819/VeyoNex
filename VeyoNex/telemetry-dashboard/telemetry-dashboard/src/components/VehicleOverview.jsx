import carImage
  from "../assets/car.png";

export default function VehicleOverview({
  telemetry,
  driver,
  health,
  tripActive
}) {

  const engineTemp =
    Number(
      telemetry?.engineTemp
    ) || 0;

  const fuelLevel =
    Number(
      telemetry?.fuelLevel
    ) || 0;

  const odometer =
    Number(
      telemetry?.odometer
    ) || 0;

  const driverScore =
    Number(
      driver?.score
    ) || 0;

  const getTemperatureStatus = () => {

    if (engineTemp > 110) {
      return "critical";
    }

    if (engineTemp >= 100) {
      return "warning";
    }

    return "normal";
  };

  const temperatureStatus =
    getTemperatureStatus();

  return (

    <div className="card vehicle-card">

      <div className="vehicle-card-header">

        <div>

          <h3>
            Vehicle Overview
          </h3>

          <p>
            Vehicle {telemetry.vehicleId}
          </p>

        </div>

        <span
          className={`vehicle-health ${health.toLowerCase()}`}
        >
          {health}
        </span>

      </div>

      <img
        src={carImage} className="vehicle-image"/>

      <div className="vehicle-stats">

        <div className="stat">

          <small>
            Fuel
          </small>

          <span>
            {fuelLevel.toFixed(1)}%
          </span>

        </div>

        <div className="stat">

          <small>
            Driver Score
          </small>

          <span>
            {driverScore.toFixed(0)}
          </span>

        </div>

        <div className="stat">

          <small>
            Trip
          </small>

          <span>
            {tripActive
              ? "Active"
              : "Stopped"}
          </span>

        </div>

      </div>

      <div
        className={`engine-temperature-card ${temperatureStatus}`}
      >

        <div className="engine-temperature-details">

          <span>
            Engine Temperature
          </span>

          <strong>
            {engineTemp.toFixed(1)}°C
          </strong>

        </div>

        <div className="temperature-status">

          {temperatureStatus === "critical"
            ? "Critical"
            : temperatureStatus === "warning"
              ? "Warning"
              : "Normal"}

        </div>

        <div className="engine-temperature-bar">

          <div
            className="engine-temperature-fill"
            style={{
              width: `${Math.min(
                Math.max(
                  ((engineTemp - 60) / 70) * 100,
                  0
                ),
                100
              )}%`
            }}
          />

        </div>

        <div className="temperature-scale">

          <span>
            60°C
          </span>

          <span>
            100°C
          </span>

          <span>
            130°C
          </span>

        </div>

      </div>

      <div className="odometer-section">

        <div className="odometer-header">

          <span>
            Total Distance Driven
          </span>

          <strong>
            {odometer.toFixed(1)} km
          </strong>

        </div>

        <div className="odometer-bar">

          <div
            className="odometer-fill"
            style={{
              width: `${Math.min(
                (odometer / 1000) * 100,
                100
              )}%`
            }}
          />

        </div>

      </div>

    </div>
  );
}