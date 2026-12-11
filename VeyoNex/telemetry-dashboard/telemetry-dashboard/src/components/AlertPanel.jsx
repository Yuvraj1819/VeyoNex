export default function AlertPanel({ alerts }) {
  const getAlertColor = (type) => {

    switch (type) {

      case "OVERSPEED":
        return "#ef4444";

      case "OVERHEAT":
        return "#dc2626";

      case "LOW_FUEL":
        return "#f59e0b";

      case "IDLE_VEHICLE":
        return "#3b82f6";

      default:
        return "#22c55e";
    }
  };
  return (
    <div className="card">

      <h3>Alerts</h3>

      {alerts.length === 0 ? (
        <p>No Alerts</p>
      ) : (
        alerts.map((alert) => (
          <div
  key={alert.id}
  style={{
    borderLeft:
      `5px solid ${getAlertColor(alert.alertType)}`,
    paddingLeft: "12px",
    marginBottom: "12px"
  }}
>
            <strong>
              {alert.alertType}
            </strong>

            <p>
              {alert.message}
            </p>
          </div>
        ))
      )}

    </div>
  );
}