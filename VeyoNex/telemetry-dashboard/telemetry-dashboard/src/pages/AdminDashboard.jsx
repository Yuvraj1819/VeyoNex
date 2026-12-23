import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import FleetMap from "../components/FleetMap";
import api from "../api/api";
import ThemeToggle
  from "../components/ThemeToggle";
export default function AdminDashboard() {
  const navigate = useNavigate();
  const [drivers, setDrivers] = useState([]);
  const [vehicles, setVehicles] = useState([]);
  const [trips, setTrips] = useState([]);
  const [alerts, setAlerts] = useState([]);
  const [maintenance, setMaintenance] = useState([]);

  const [
    pendingDrivers,
    setPendingDrivers
  ] = useState([]);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [lastUpdated, setLastUpdated] = useState("");

  const user = useMemo(() => {
    try {
      return JSON.parse(
        localStorage.getItem("user") || "null"
      );
    } catch {
      return null;
    }
  }, []);

  useEffect(() => {
    if (!user || user.role !== "ADMIN") {
      navigate("/", {
        replace: true
      });
    }
  }, [navigate, user]);

  useEffect(() => {
    if (!user || user.role !== "ADMIN") {
      return undefined;
    }

    const loadAdminData = async () => {
      try {
        setError("");

        const [
          driversResponse,
          vehiclesResponse,
          tripsResponse,
          alertsResponse,
          maintenanceResponse,
          pendingDriversResponse
        ] = await Promise.all([
          api.get("/api/admin/drivers"),
          api.get("/api/admin/vehicles"),
          api.get("/api/admin/trips"),
          api.get("/api/admin/alerts"),
          api.get("/api/admin/maintenance"),
          api.get(
            "/api/admin/driver-approvals/pending"
          )
        ]);

        setDrivers(
          driversResponse.data || []
        );

        setVehicles(
          vehiclesResponse.data || []
        );

        setTrips(
          tripsResponse.data || []
        );

        setAlerts(
          alertsResponse.data || []
        );

        setMaintenance(
          maintenanceResponse.data || []
        );
        setPendingDrivers(
          pendingDriversResponse.data || []
        );

        setLastUpdated(
          new Date().toLocaleTimeString()
        );
      } catch (requestError) {
        console.error(
          "Admin dashboard error:",
          requestError
        );

        setError(
          "Unable to load fleet data. Check the backend and simulator."
        );
      } finally {
        setLoading(false);
      }
    };

    loadAdminData();

    const eventSource = new EventSource(
      "http://localhost:8080/api/telemetry/stream"
    );

    eventSource.addEventListener("maintenance", (event) => {
      try {
        const incoming = JSON.parse(event.data);
        setMaintenance((previous) => {
          const filtered = previous.filter(
            (item) => item.id !== incoming.id
          );
          return [incoming, ...filtered];
        });
      } catch (parseError) {
        console.error(
          "Invalid SSE maintenance event:",
          parseError
        );
      }
    });

    const intervalId = window.setInterval(
      loadAdminData,
      5000
    );

    return () => {
      window.clearInterval(intervalId);
      eventSource.close();
    };
  }, [user]);

  const activeTrips = trips.filter(
    (trip) => trip.active === true
  );

  const criticalVehicles = vehicles.filter(
    (vehicle) =>
      Number(vehicle.engineTemp) > 110 ||
      Number(vehicle.fuelLevel) < 15
  );

  const latestAlerts = alerts
    .slice(-8)
    .reverse();

  const latestMaintenance = [...maintenance]
    .sort((a, b) => {
      const aTime = a.createdAt ? new Date(a.createdAt).getTime() : 0;
      const bTime = b.createdAt ? new Date(b.createdAt).getTime() : 0;
      if (bTime !== aTime) {
        return bTime - aTime;
      }
      return (Number(b.id) || 0) - (Number(a.id) || 0);
    })
    .slice(0, 6);
  const approveDriver = async (
    driverId
  ) => {

    try {

      const response =
        await api.post(
          `/api/admin/driver-approvals/${driverId}/approve`
        );

      alert(
        `Driver approved. Vehicle ${response.data.vehicleId} assigned`
      );

      window.location.reload();

    } catch (error) {

      alert(
        error.response?.data?.message ||
        "Unable to approve driver"
      );
    }
  };

  const rejectDriver = async (
    driverId
  ) => {

    try {

      await api.post(
        `/api/admin/driver-approvals/${driverId}/reject`
      );

      alert(
        "Driver registration rejected"
      );

      window.location.reload();

    } catch (error) {

      alert(
        error.response?.data?.message ||
        "Unable to reject driver"
      );
    }
  };
  const logout = () => {
    localStorage.removeItem("user");

    navigate("/", {
      replace: true
    });
  };

  if (!user || user.role !== "ADMIN") {
    return null;
  }

  if (loading) {
    return (
      <div className="admin-loading">
        <h2>Loading fleet data...</h2>
      </div>
    );
  }

  return (
    <div className="admin-dashboard">

      {/* HEADER */}

      <header className="admin-header">
        <div>
          <span className="admin-eyebrow">
            Fleet Operations
          </span>

          <h1>
            Fleet Operations Center
          </h1>

          <p>
            Live fleet status
            {lastUpdated &&
              ` · Updated ${lastUpdated}`}
          </p>
        </div>

        <div className="header-actions">

          <ThemeToggle />

          <button
            className="admin-logout-button"
            onClick={logout}
          >
            Logout
          </button>

        </div>
      </header>

      {/* ERROR MESSAGE */}

      {error && (
        <div className="admin-error">
          {error}
        </div>
      )}

      {/* OVERVIEW CARDS */}

      <section className="admin-kpi-grid">
        <article className="admin-kpi-card">
          <span>Registered Drivers</span>
          <strong>{drivers.length}</strong>
        </article>

        <article className="admin-kpi-card">
          <span>Monitored Vehicles</span>
          <strong>{vehicles.length}</strong>
        </article>

        <article className="admin-kpi-card">
          <span>Active Trips</span>
          <strong>{activeTrips.length}</strong>
        </article>

        <article className="admin-kpi-card warning">
          <span>Recorded Alerts</span>
          <strong>{alerts.length}</strong>
        </article>

        <article className="admin-kpi-card warning">
          <span>Critical Vehicles</span>
          <strong>
            {criticalVehicles.length}
          </strong>
        </article>
      </section>
      <section className="admin-panel">

        <div className="admin-panel-heading">

          <div>

            <span className="admin-eyebrow">
              Driver Onboarding
            </span>

            <h2>
              Pending Driver Registrations
            </h2>

          </div>

          <span className="panel-count">
            {pendingDrivers.length}
          </span>

        </div>

        {pendingDrivers.length === 0 ? (

          <p className="admin-empty">
            No pending registrations.
          </p>

        ) : (

          <div className="approval-list">

            {pendingDrivers.map(
              (driver) => (

                <div
                  key={driver.id}
                  className="approval-card"
                >

                  <div>

                    <h4>
                      {driver.fullName}
                    </h4>

                    <p>
                      {driver.username}
                    </p>

                    <p>
                      {driver.email}
                    </p>

                    <p>
                      License:
                      {" "}
                      {driver.licenseNumber}
                    </p>

                  </div>

                  <div className="approval-actions">

                    <button
                      className="approve-button"
                      onClick={() =>
                        approveDriver(driver.id)
                      }
                    >
                      Approve
                    </button>

                    <button
                      className="reject-button"
                      onClick={() =>
                        rejectDriver(driver.id)
                      }
                    >
                      Reject
                    </button>

                  </div>

                </div>

              )
            )}

          </div>

        )}

      </section>
      {/* FLEET MAP */}

      <section className="admin-panel">

        <div className="admin-panel-heading">

          <div>

            <span className="admin-eyebrow">
              Fleet Tracking
            </span>

            <h2>Live Vehicle Map</h2>

          </div>

        </div>

        <FleetMap
          vehicles={vehicles}
        />

      </section>
      {/* VEHICLE STATUS */}

      <section className="admin-panel">
        <div className="admin-panel-heading">
          <div>
            <span className="admin-eyebrow">
              Live Monitoring
            </span>

            <h2>Vehicle Status</h2>
          </div>
        </div>

        {vehicles.length === 0 ? (
          <p className="admin-empty">
            No vehicle telemetry available.
          </p>
        ) : (
          <div className="admin-table-wrapper">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Vehicle</th>
                  <th>Speed</th>
                  <th>Fuel</th>
                  <th>Engine Temp</th>
                  <th>RPM</th>
                  <th>Condition</th>
                </tr>
              </thead>

              <tbody>
                {vehicles.map((vehicle) => {
                  const critical =
                    Number(
                      vehicle.engineTemp
                    ) > 110 ||
                    Number(
                      vehicle.fuelLevel
                    ) < 15;

                  return (
                    <tr key={vehicle.vehicleId}>
                      <td>
                        Car {vehicle.vehicleId}
                      </td>

                      <td>
                        {formatNumber(
                          vehicle.speed
                        )}{" "}
                        km/h
                      </td>

                      <td>
                        {formatNumber(
                          vehicle.fuelLevel
                        )}
                        %
                      </td>

                      <td>
                        {formatNumber(
                          vehicle.engineTemp
                        )}
                        °C
                      </td>

                      <td>
                        {vehicle.rpm || 0}
                      </td>

                      <td>
                        <span
                          className={
                            critical
                              ? "status-badge critical"
                              : "status-badge healthy"
                          }
                        >
                          {critical
                            ? "Attention"
                            : "Healthy"}
                        </span>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* REGISTERED DRIVERS */}

      <section className="admin-panel">
        <div className="admin-panel-heading">
          <div>
            <span className="admin-eyebrow">
              Driver Management
            </span>

            <h2>Registered Drivers</h2>
          </div>
        </div>

        {drivers.length === 0 ? (
          <p className="admin-empty">
            No drivers registered.
          </p>
        ) : (
          <div className="admin-table-wrapper">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Driver</th>
                  <th>Username</th>
                  <th>Email</th>
                  <th>License</th>
                  <th>Vehicle</th>
                </tr>
              </thead>

              <tbody>
                {drivers.map((driver) => (
                  <tr key={driver.id}>
                    <td>
                      {driver.fullName ||
                        "Unnamed Driver"}
                    </td>

                    <td>{driver.username}</td>

                    <td>
                      {driver.email ||
                        "Not set"}
                    </td>

                    <td>
                      {driver.licenseNumber ||
                        "Not set"}
                    </td>

                    <td>
                      {driver.vehicleId
                        ? `Car ${driver.vehicleId}`
                        : "Not assigned"}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* ALERTS AND MAINTENANCE */}

      <div className="admin-two-column">

        <section className="admin-panel">
          <div className="admin-panel-heading">
            <div>
              <span className="admin-eyebrow">
                Safety Feed
              </span>

              <h2>Recent Alerts</h2>
            </div>

            <span className="panel-count">
              {alerts.length}
            </span>
          </div>

          {latestAlerts.length === 0 ? (
            <p className="admin-empty">
              No alerts recorded.
            </p>
          ) : (
            <div className="admin-feed">
              {latestAlerts.map((alert) => (
                <article
                  className={`admin-feed-item ${getAlertClass(
                    alert.alertType)}`}
                  key={alert.id}
                >
                  <div>
                    <strong>
                      {formatEnum(
                        alert.alertType
                      )}
                    </strong>

                    <p>
                      {alert.message ||
                        "Vehicle warning detected"}
                    </p>
                  </div>

                  <span>
                    Car {alert.vehicleId}
                  </span>
                </article>
              ))}
            </div>
          )}
        </section>

        <section className="admin-panel">
          <div className="admin-panel-heading">
            <div>
              <span className="admin-eyebrow">
                Service Center · Read-Only Advisory
              </span>

              <h2>Maintenance Advisory</h2>
            </div>

            <div className="admin-maintenance-actions">
              <span className="advisory-pill">
                Advisory Only
              </span>

              <span className="panel-count">
                {maintenance.length}
              </span>
            </div>
          </div>

          {latestMaintenance.length === 0 ? (
            <p className="admin-empty">
              No alerts or AI suggestions available.
            </p>
          ) : (
            <div className="admin-feed">
              {latestMaintenance.map(
                (item) => {
                  const urgencyKey = getUrgencyKey(item);
                  const urgencyLabel = item.urgency
                    ? item.urgency.toUpperCase()
                    : urgencyKey.toUpperCase();
                  const sourceMeta = getMaintenanceSourceMeta(item.source);
                  const confidence = formatConfidence(item.confidence);

                  return (
                    <article
                      className={`admin-feed-item maintenance ${getMaintenanceClass(
                        item
                      )}`}
                      key={item.id}
                    >
                      <div className="admin-maintenance-body">
                        <div className="maintenance-badges">
                          <span className={`urgency-badge ${urgencyKey}`}>
                            {urgencyLabel}
                          </span>

                          {sourceMeta && (
                            <span className={`source-badge ${sourceMeta.key}`}>
                              {sourceMeta.label}
                            </span>
                          )}

                          {confidence && (
                            <span className="confidence-badge">
                              {confidence} confidence
                            </span>
                          )}
                        </div>

                        <strong>
                          {item.component || item.recommendation}
                        </strong>

                        <p>
                          {item.predictedIssue ||
                            item.reason ||
                            "Inspection recommended"}
                        </p>

                        {item.recommendedAction && (
                          <p className="admin-maintenance-action">
                            <strong>Action:</strong> {item.recommendedAction}
                          </p>
                        )}

                        {item.estimatedTimeframe && (
                          <p className="admin-maintenance-meta">
                            Timeframe: {item.estimatedTimeframe}
                          </p>
                        )}
                      </div>

                      <span>
                        Car {item.vehicleId}
                      </span>
                    </article>
                  );
                }
              )}
            </div>
          )}
        </section>

      </div>

      {/* TRIPS */}

      <section className="admin-panel">
        <div className="admin-panel-heading">
          <div>
            <span className="admin-eyebrow">
              Operations History
            </span>

            <h2>Trips</h2>
          </div>
        </div>

        {trips.length === 0 ? (
          <p className="admin-empty">
            No trips available.
          </p>
        ) : (
          <div className="admin-table-wrapper">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Vehicle</th>
                  <th>Distance</th>
                  <th>Average Speed</th>
                  <th>Maximum Speed</th>
                  <th>Duration</th>
                  <th>Status</th>
                </tr>
              </thead>

              <tbody>
                {[...trips]
                  .reverse()
                  .map((trip) => (
                    <tr key={trip.id}>
                      <td>
                        Car {trip.vehicleId}
                      </td>

                      <td>
                        {formatNumber(
                          trip.totalDistance
                        )}{" "}
                        km
                      </td>

                      <td>
                        {formatNumber(
                          trip.averageSpeed
                        )}{" "}
                        km/h
                      </td>

                      <td>
                        {formatNumber(
                          trip.maxSpeed
                        )}{" "}
                        km/h
                      </td>

                      <td>
                        {formatDuration(
                          trip.tripDurationSeconds
                        )}
                      </td>

                      <td>
                        <span
                          className={
                            trip.active
                              ? "status-badge active"
                              : "status-badge completed"
                          }
                        >
                          {trip.active
                            ? "Active"
                            : "Completed"}
                        </span>
                      </td>
                    </tr>
                  ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

    </div>
  );
}

function formatNumber(value) {
  const number = Number(value);

  if (!Number.isFinite(number)) {
    return "0.0";
  }

  return number.toFixed(1);
}

function formatDuration(seconds) {
  const totalSeconds =
    Number(seconds) || 0;

  const minutes =
    Math.floor(totalSeconds / 60);

  const remainingSeconds =
    totalSeconds % 60;

  return `${minutes}m ${remainingSeconds}s`;
}

function formatEnum(value) {
  if (!value) {
    return "Alert";
  }

  return value
    .replaceAll("_", " ")
    .toLowerCase()
    .replace(
      /\b\w/g,
      (letter) =>
        letter.toUpperCase()
    );
} function getAlertClass(
  alertType
) {

  const type =
    alertType?.toUpperCase() || "";

  if (
    type.includes("OVERHEAT") ||
    type.includes("ENGINE") ||
    type.includes("CRITICAL")
  ) {
    return "critical";
  }

  if (
    type.includes("OVERSPEED") ||
    type.includes("FUEL")
  ) {
    return "warning";
  }

  return "info";
}
function getUrgencyKey(item) {
  const urgency = (item?.urgency || "").toUpperCase();
  if (
    urgency === "LOW" ||
    urgency === "MEDIUM" ||
    urgency === "HIGH" ||
    urgency === "CRITICAL"
  ) {
    return urgency.toLowerCase();
  }

  const text = (
    item?.reason ||
    item?.recommendation ||
    ""
  ).toUpperCase();

  if (text.includes("CRITICAL") || text.includes("URGENT")) {
    return "critical";
  }

  if (text.includes("HIGH")) {
    return "high";
  }

  if (text.includes("WARNING") || text.includes("SOON")) {
    return "medium";
  }

  return "low";
}

function getMaintenanceSourceMeta(source) {
  const normalized = (source || "").toUpperCase();
  if (normalized === "AI_PREDICTIVE" || normalized === "GEMINI_AI") {
    return { key: "ai", label: "AI Suggestion" };
  }
  if (normalized === "RULE_BASED" || normalized === "FALLBACK_RULE") {
    return { key: "rule", label: "Instant Safety Alert" };
  }
  return null;
}

function formatConfidence(value) {
  if (value === null || value === undefined || value === "") {
    return null;
  }
  const numeric = Number(value);
  if (!Number.isFinite(numeric)) {
    return null;
  }
  const pct = numeric <= 1 ? Math.round(numeric * 100) : Math.round(numeric);
  return `${Math.max(0, Math.min(100, pct))}%`;
}

function getMaintenanceClass(
  item
) {
  const urgencyKey = getUrgencyKey(item);

  if (
    urgencyKey === "critical" ||
    urgencyKey === "high"
  ) {
    return "critical";
  }

  if (urgencyKey === "medium") {
    return "warning";
  }

  return "info";
}