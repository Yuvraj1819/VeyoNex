import {
  useEffect,
  useRef,
  useState
} from "react";

import api from "../api/api";
import ThemeToggle
  from "../components/ThemeToggle";
import MiniMapCard from "../components/MiniMapCard";
import VehicleOverview from "../components/VehicleOverview";
import CarSpeedometer from "../components/CarSpeedometer";
import MaintenancePanel from "../components/MaintenancePanel";
import TripSummary from "../components/TripSummary";
import SpeedChart from "../components/SpeedChart";
import RouteHistoryMap from "../components/RouteHistoryMap";
import EngineTempChart
  from "../components/EngineTempChart";

const formatAlertType = (alertType) => {
  if (!alertType) {
    return "Vehicle Alert";
  }

  return alertType.replaceAll("_", " ");
};

const getAlertSeverity = (alertType) => {
  const type =
    alertType?.toUpperCase() || "";

  if (
    type.includes("OVERHEAT") ||
    type.includes("ENGINE_TEMP") ||
    type.includes("TEMPERATURE") ||
    type.includes("CRITICAL")
  ) {
    return "critical";
  }

  if (
    type.includes("OVERSPEED") ||
    type.includes("SPEED") ||
    type.includes("FUEL")
  ) {
    return "warning";
  }

  return "info";
};

const getAlertKey = (alert) => {
  if (
    alert.id !== null &&
    alert.id !== undefined
  ) {
    return String(alert.id);
  }

  return [
    alert.vehicleId,
    alert.alertType,
    alert.createdAt,
    alert.message
  ].join("-");
};

export default function DriverDashboard() {
  const [user] = useState(() => {
    try {
      return JSON.parse(
        localStorage.getItem("user")
      );
    } catch {
      return null;
    }
  });

  const vehicleId =
    Number(user?.vehicleId);

  const [telemetry, setTelemetry] =
    useState(null);

  const [driver, setDriver] =
    useState(null);

  const [alerts, setAlerts] =
    useState([]);

  const [maintenance, setMaintenance] =
    useState([]);

  const [trips, setTrips] =
    useState([]);

  const [routePoints, setRoutePoints] =
    useState([]);

  const [tripActive, setTripActive] =
    useState(false);

  const [lastUpdated, setLastUpdated] =
    useState("");

  const [speedHistory, setSpeedHistory] =
    useState([]);
  const [
    engineTempHistory,
    setEngineTempHistory
  ] = useState([]);
  const [
    showMaintenance,
    setShowMaintenance
  ] = useState(false);

  const [
    analyzingMaintenance,
    setAnalyzingMaintenance
  ] = useState(false);

  const [
    maintenanceError,
    setMaintenanceError
  ] = useState("");

  const [showAlerts, setShowAlerts] =
    useState(false);

  const [popupAlert, setPopupAlert] =
    useState(null);

  const alertsInitializedRef =
    useRef(false);

  const knownAlertIdsRef =
    useRef(new Set());

  const lastPopupTimeRef =
    useRef(new Map());

  const popupTimerRef =
    useRef(null);

  const notificationRef =
    useRef(null);

  useEffect(() => {
    if (
      !user ||
      user.role !== "DRIVER"
    ) {
      window.location.href = "/";
    }
  }, [user]);

  const startTrip = async () => {
    try {
      await api.post(
        `/api/trips/start/${vehicleId}`
      );

      setTripActive(true);
      setRoutePoints([]);
    } catch (error) {
      console.error(
        "Unable to start trip:",
        error
      );

      alert(
        error.response?.data?.message ||
        "Unable to start trip"
      );
    }
  };

  const stopTrip = async () => {
    try {
      await api.post(
        `/api/trips/stop/${vehicleId}`
      );

      setTripActive(false);
    } catch (error) {
      console.error(
        "Unable to stop trip:",
        error
      );

      alert(
        error.response?.data?.message ||
        "Unable to stop trip"
      );
    }
  };

  const runMaintenanceAnalysis = async () => {
    setAnalyzingMaintenance(true);
    setMaintenanceError("");

    try {
      const response = await api.post(
        `/api/maintenance/analyze/${vehicleId}`
      );

      const created = response.data;
      if (created) {
        setMaintenance((previous) => {
          const filtered = previous.filter(
            (item) => item.id !== created.id
          );
          return [created, ...filtered];
        });
      }
    } catch (error) {
      console.error(
        "Unable to run AI maintenance analysis:",
        error
      );

      setMaintenanceError(
        error.response?.status === 404
          ? "No telemetry recorded for this vehicle yet."
          : "Unable to complete AI maintenance analysis right now."
      );
    } finally {
      setAnalyzingMaintenance(false);
    }
  };

  const logout = () => {
    localStorage.removeItem("token");
    localStorage.removeItem("user");

    window.location.href = "/";
  };

  useEffect(() => {
    if (!showAlerts) {
      return undefined;
    }

    const closeAlertDropdown = (event) => {
      if (
        notificationRef.current &&
        !notificationRef.current.contains(
          event.target
        )
      ) {
        setShowAlerts(false);
      }
    };

    document.addEventListener(
      "mousedown",
      closeAlertDropdown
    );

    return () => {
      document.removeEventListener(
        "mousedown",
        closeAlertDropdown
      );
    };
  }, [showAlerts]);

  useEffect(() => {
    if (
      !user ||
      user.role !== "DRIVER" ||
      !Number.isFinite(vehicleId)
    ) {
      return undefined;
    }

    let componentActive = true;

    const processNewAlerts = (
      vehicleAlerts
    ) => {
      /*
       * Existing alerts are remembered during
       * the first load without showing pop-ups.
       */
      if (!alertsInitializedRef.current) {
        vehicleAlerts.forEach((alert) => {
          knownAlertIdsRef.current.add(
            getAlertKey(alert)
          );
        });

        alertsInitializedRef.current =
          true;

        return;
      }

      const newAlerts =
        vehicleAlerts.filter(
          (alert) =>
            !knownAlertIdsRef.current.has(
              getAlertKey(alert)
            )
        );

      newAlerts.forEach((alert) => {
        knownAlertIdsRef.current.add(
          getAlertKey(alert)
        );
      });

      if (newAlerts.length === 0) {
        return;
      }

      const newestAlert =
        newAlerts[newAlerts.length - 1];

      const popupSignature = [
        newestAlert.vehicleId,
        newestAlert.alertType
      ].join("-");

      const currentTime =
        Date.now();

      const previousPopupTime =
        lastPopupTimeRef.current.get(
          popupSignature
        ) || 0;

      const popupCooldownMs =
        60000;

      if (
        currentTime - previousPopupTime <
        popupCooldownMs
      ) {
        return;
      }

      lastPopupTimeRef.current.set(
        popupSignature,
        currentTime
      );

      setPopupAlert(newestAlert);

      if (popupTimerRef.current) {
        window.clearTimeout(
          popupTimerRef.current
        );
      }

      popupTimerRef.current =
        window.setTimeout(() => {
          setPopupAlert(null);
        }, 5000);
    };

    const loadRouteHistory = async (
      vehicleTrips
    ) => {
      if (vehicleTrips.length === 0) {
        if (componentActive) {
          setRoutePoints([]);
        }

        return;
      }

      const sortedVehicleTrips =
        [...vehicleTrips].sort(
          (firstTrip, secondTrip) => {
            const firstId =
              Number(firstTrip.id) || 0;

            const secondId =
              Number(secondTrip.id) || 0;

            return firstId - secondId;
          }
        );

      const latestVehicleTrip =
        sortedVehicleTrips[
        sortedVehicleTrips.length - 1
        ];

      try {
        const routeResponse =
          await api.get(
            `/api/trip-routes/trip/${latestVehicleTrip.id}`
          );

        if (componentActive) {
          setRoutePoints(
            routeResponse.data || []
          );
        }
      } catch (routeError) {
        console.error(
          "Unable to load route history:",
          routeError
        );

        if (componentActive) {
          setRoutePoints([]);
        }
      }
    };

    const loadData = async () => {
      try {
        const [
          telemetryRes,
          driverRes,
          activeTripRes,
          alertRes,
          maintenanceRes,
          tripRes
        ] = await Promise.all([
          api.get(
            `/api/telemetry/latest/${vehicleId}`
          ),

          api.get(
            `/api/driver-behavior/${vehicleId}`
          ),

          api.get(
            `/api/trips/active/${vehicleId}`
          ),

          api.get("/api/alerts"),

          api.get("/api/maintenance"),

          api.get("/api/trips")
        ]);

        if (!componentActive) {
          return;
        }

        const latestTelemetry =
          telemetryRes.data;

        setTelemetry(latestTelemetry);
        setDriver(driverRes.data);

        const activeTripData =
          activeTripRes.data;

        setTripActive(
          activeTripData === true ||
          activeTripData?.active === true
        );

        const vehicleAlerts =
          (alertRes.data || []).filter(
            (alert) =>
              Number(alert.vehicleId) ===
              vehicleId
          );

        processNewAlerts(vehicleAlerts);
        setAlerts(vehicleAlerts);

        const vehicleMaintenance =
          (maintenanceRes.data || [])
            .filter(
              (item) =>
                Number(item.vehicleId) ===
                vehicleId
            );

        setMaintenance(
          vehicleMaintenance
        );

        const vehicleTrips =
          (tripRes.data || []).filter(
            (trip) =>
              Number(trip.vehicleId) ===
              vehicleId
          );

        setTrips(vehicleTrips);

        await loadRouteHistory(
          vehicleTrips
        );

        const currentTime =
          new Date()
            .toLocaleTimeString();

        setLastUpdated(currentTime);

        if (
          latestTelemetry?.speed !==
          undefined
        ) {

          setSpeedHistory(
            (previousHistory) => [

              ...previousHistory.slice(-20),

              {
                time: currentTime,

                speed:
                  Number(
                    latestTelemetry.speed
                  ) || 0
              }
            ]
          );
        }

        if (
          latestTelemetry?.engineTemp !==
          undefined
        ) {

          setEngineTempHistory(
            (previousHistory) => [

              ...previousHistory.slice(-20),

              {
                time: currentTime,

                temperature:
                  Number(
                    latestTelemetry.engineTemp
                  ) || 0
              }
            ]
          );
        }
      } catch (error) {
        console.error(
          "Unable to load driver data:",
          error
        );
      }
    };

    loadData();

    const eventSource =
      new EventSource(
        "http://localhost:8080/api/telemetry/stream"
      );

    eventSource.onopen = () => {
      console.log("SSE Connected");
    };

    eventSource.onerror = (error) => {
      console.error(
        "SSE connection error:",
        error
      );
    };

    eventSource.onmessage = (event) => {
      try {
        const incomingTelemetry =
          JSON.parse(event.data);

        if (
          Number(
            incomingTelemetry.vehicleId
          ) !== vehicleId
        ) {
          return;
        }

        setTelemetry(
          incomingTelemetry
        );

        const currentTime =
          new Date()
            .toLocaleTimeString();

        setLastUpdated(currentTime);

        setSpeedHistory(
          (previousHistory) => [
            ...previousHistory.slice(-20),
            {
              time: currentTime,
              speed:
                Number(
                  incomingTelemetry.speed
                ) || 0
            }
          ]
        );
        setEngineTempHistory(
          (previousHistory) => [

            ...previousHistory.slice(-20),

            {
              time: currentTime,

              temperature:
                Number(
                  incomingTelemetry.engineTemp
                ) || 0
            }
          ]
        );
      } catch (error) {
        console.error(
          "Invalid SSE telemetry:",
          error
        );
      }
    };

    eventSource.addEventListener("maintenance", (event) => {
      try {
        const incomingMaintenance =
          JSON.parse(event.data);

        if (
          Number(
            incomingMaintenance.vehicleId
          ) !== vehicleId
        ) {
          return;
        }

        setMaintenance((previous) => {
          const filtered = previous.filter(
            (item) => item.id !== incomingMaintenance.id
          );
          return [incomingMaintenance, ...filtered];
        });
      } catch (error) {
        console.error(
          "Invalid SSE maintenance event:",
          error
        );
      }
    });

    /*
     * Live telemetry arrives through SSE.
     * Other dashboard data refreshes every
     * ten seconds through REST APIs.
     */
    const interval =
      window.setInterval(
        loadData,
        10000
      );

    return () => {
      componentActive = false;

      window.clearInterval(interval);

      eventSource.close();

      if (popupTimerRef.current) {
        window.clearTimeout(
          popupTimerRef.current
        );
      }
    };
  }, [user, vehicleId]);

  if (
    !user ||
    user.role !== "DRIVER"
  ) {
    return null;
  }

  if (
    !telemetry ||
    !driver
  ) {
    return (
      <h2 className="driver-loading">
        Loading...
      </h2>
    );
  }

  const sortedTrips =
    [...trips].sort(
      (firstTrip, secondTrip) => {
        const firstId =
          Number(firstTrip.id) || 0;

        const secondId =
          Number(secondTrip.id) || 0;

        return firstId - secondId;
      }
    );

  const latestTrip =
    sortedTrips.length > 0
      ? sortedTrips[
      sortedTrips.length - 1
      ]
      : null;

  let health = "Healthy";

  if (
    Number(telemetry.engineTemp) > 110
  ) {
    health = "Critical";
  } else if (
    Number(telemetry.fuelLevel) < 15
  ) {
    health = "Warning";
  }

  return (
    <div className="dashboard">

      {/* NEW ALERT POP-UP */}

      {popupAlert && (
        <div
          className={`alert-popup ${getAlertSeverity(
            popupAlert.alertType
          )}`}
        >
          <button
            type="button"
            className="alert-popup-close"
            onClick={() =>
              setPopupAlert(null)
            }
            aria-label="Close alert notification"
          >
            ×
          </button>

          <div className="alert-popup-icon">
            !
          </div>

          <div className="alert-popup-content">
            <strong>
              {formatAlertType(
                popupAlert.alertType
              )}
            </strong>

            <p>
              {popupAlert.message ||
                `Alert detected for Vehicle ${vehicleId}`}
            </p>
          </div>
        </div>
      )}

      {/* HEADER */}

      <div className="header">

        <div>
          <h1>
            Connected Vehicle Telemetry Viewer
          </h1>

          <p>
            Vehicle {vehicleId}
            {" • "}
            {lastUpdated}
            {" • "}

            <span className="status">
              {tripActive
                ? "Active Trip"
                : "Trip Stopped"}
            </span>
          </p>
        </div>

        <div className="header-actions">

          {/* ALERT BELL */}

          <div
            className="notification-wrapper"
            ref={notificationRef}
          >
            <button
              type="button"
              className="notification-button"
              onClick={() =>
                setShowAlerts(
                  (current) => !current
                )
              }
              aria-label="Show vehicle alerts"
              aria-expanded={showAlerts}
            >
              <span
                className="notification-bell"
                aria-hidden="true"
              >
                🔔
              </span>

              {alerts.length > 0 && (
                <span className="notification-count">
                  {alerts.length > 99
                    ? "99+"
                    : alerts.length}
                </span>
              )}
            </button>

            {showAlerts && (
              <div className="notification-dropdown">

                <div className="notification-header">
                  <h3>
                    Vehicle Alerts
                  </h3>

                  <span>
                    {alerts.length}
                  </span>
                </div>

                {alerts.length === 0 ? (
                  <p className="notification-empty">
                    No alerts available
                  </p>
                ) : (
                  <div className="notification-list">
                    {alerts
                      .slice(-10)
                      .reverse()
                      .map((alert) => (
                        <div
                          key={
                            getAlertKey(alert)
                          }
                          className={`notification-item ${getAlertSeverity(
                            alert.alertType
                          )}`}
                        >
                          <div className="notification-status-dot" />

                          <div>
                            <strong>
                              {formatAlertType(
                                alert.alertType
                              )}
                            </strong>

                            <p>
                              {alert.message ||
                                `Vehicle ${alert.vehicleId}`}
                            </p>
                          </div>
                        </div>
                      ))}
                  </div>
                )}

              </div>
            )}
          </div>

          {/* TRIP BUTTONS */}

          <div className="trip-buttons">
            <button
              className="start-btn"
              disabled={tripActive}
              onClick={startTrip}
            >
              Start Trip
            </button>

            <button
              className="stop-btn"
              disabled={!tripActive}
              onClick={stopTrip}
            >
              Stop Trip
            </button>
          </div>

          {/* LOGOUT */}
          <ThemeToggle />
          <button
            type="button"
            className="driver-logout-button"
            onClick={logout}
          >
            Logout
          </button>

        </div>
      </div>

      {/* LIVE VEHICLE OVERVIEW */}

      <div className="hero-grid">
        <MiniMapCard
          latitude={telemetry.latitude}
          longitude={telemetry.longitude}
        />

        <VehicleOverview
          telemetry={telemetry}
          driver={driver}
          health={health}
          tripActive={tripActive}
        />

        <CarSpeedometer
          speed={telemetry.speed}
          rpm={telemetry.rpm}
        />
      </div>

      {/* TRIP SUMMARY */}

      <div className="section">
        <TripSummary
          trip={latestTrip}
        />
      </div>

      {/* ROUTE HISTORY */}

      <div className="section">
        <RouteHistoryMap
          routePoints={routePoints}
        />
      </div>

      {/* MAINTENANCE */}

      <div className="section">
        <div
          className="accordion"
          onClick={() =>
            setShowMaintenance(
              (current) => !current
            )
          }
        >
          Recommended Maintenance
        </div>

        {showMaintenance && (
          <MaintenancePanel
            recommendations={
              maintenance
            }
            onAnalyze={runMaintenanceAnalysis}
            analyzing={analyzingMaintenance}
            analyzeError={maintenanceError}
          />
        )}
      </div>

      {/* SPEED TREND */}

      <div className="section telemetry-charts-grid">

        <SpeedChart
          data={speedHistory}
        />

        <EngineTempChart
          data={engineTempHistory}
        />

      </div>

    </div>
  );
}