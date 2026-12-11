export default function EngineTempChart({
  data = []
}) {
  const chartData = data
    .map((item) => ({
      time: item.time || "",

      value:
        Number(item.temperature) ||
        Number(item.engineTemp) ||
        0
    }))
    .slice(-20);

  return (
    <TemperatureLineChart
      data={chartData}
    />
  );
}

function TemperatureLineChart({
  data
}) {
  const width = 700;
  const height = 300;

  const padding = {
    top: 20,
    right: 25,
    bottom: 45,
    left: 55
  };

  const chartWidth =
    width - padding.left - padding.right;

  const chartHeight =
    height - padding.top - padding.bottom;

  const minimumValue = 60;
  const maximumValue = 130;

  if (data.length === 0) {
    return (
      <div className="card engine-temp-chart-card">

        <div className="chart-heading">
          <div>
            <h3>
              Engine Temperature
            </h3>

            <p>
              Live engine temperature trend
            </p>
          </div>

          <span className="temp-chart-unit">
            °C
          </span>
        </div>

        <p className="chart-empty">
          No temperature data available.
        </p>

      </div>
    );
  }

  const points =
    data.map((item, index) => {
      const denominator =
        Math.max(data.length - 1, 1);

      const x =
        padding.left +
        (index / denominator) *
          chartWidth;

      const limitedValue =
        Math.min(
          Math.max(
            item.value,
            minimumValue
          ),
          maximumValue
        );

      const y =
        padding.top +
        chartHeight -
        ((limitedValue -
          minimumValue) /
          (maximumValue -
            minimumValue)) *
          chartHeight;

      return {
        ...item,
        x,
        y
      };
    });

  const polylinePoints =
    points
      .map(
        (point) =>
          `${point.x},${point.y}`
      )
      .join(" ");

  const gridValues = [
    60,
    80,
    100,
    110,
    130
  ];

  const getY = (value) =>
    padding.top +
    chartHeight -
    ((value - minimumValue) /
      (maximumValue - minimumValue)) *
      chartHeight;

  return (
    <div className="card engine-temp-chart-card">

      <div className="chart-heading">
        <div>
          <h3>
            Engine Temperature
          </h3>

          <p>
            Live engine temperature trend
          </p>
        </div>

        <span className="temp-chart-unit">
          °C
        </span>
      </div>

      <div className="svg-chart-container">

        <svg
          className="telemetry-svg-chart"
          viewBox={`0 0 ${width} ${height}`}
          preserveAspectRatio="none"
          role="img"
          aria-label="Engine temperature chart"
        >
          <rect
            x={padding.left}
            y={getY(100)}
            width={chartWidth}
            height={
              getY(60) -
              getY(100)
            }
            fill="rgba(132, 204, 22, 0.04)"
          />

          <rect
            x={padding.left}
            y={getY(110)}
            width={chartWidth}
            height={
              getY(100) -
              getY(110)
            }
            fill="rgba(245, 158, 11, 0.06)"
          />

          <rect
            x={padding.left}
            y={getY(130)}
            width={chartWidth}
            height={
              getY(110) -
              getY(130)
            }
            fill="rgba(239, 68, 68, 0.05)"
          />

          {gridValues.map(
            (value) => (
              <g key={value}>
                <line
                  x1={padding.left}
                  y1={getY(value)}
                  x2={
                    width -
                    padding.right
                  }
                  y2={getY(value)}
                  stroke="#334155"
                  strokeWidth="1"
                  strokeDasharray="5 5"
                />

                <text
                  x={padding.left - 12}
                  y={getY(value) + 4}
                  fill="#94a3b8"
                  fontSize="12"
                  textAnchor="end"
                >
                  {value}
                </text>
              </g>
            )
          )}

          <line
            x1={padding.left}
            y1={padding.top}
            x2={padding.left}
            y2={
              height -
              padding.bottom
            }
            stroke="#64748b"
          />

          <line
            x1={padding.left}
            y1={
              height -
              padding.bottom
            }
            x2={
              width -
              padding.right
            }
            y2={
              height -
              padding.bottom
            }
            stroke="#64748b"
          />

          <polyline
            points={polylinePoints}
            fill="none"
            stroke="#f59e0b"
            strokeWidth="4"
            strokeLinecap="round"
            strokeLinejoin="round"
          />

          {points.map(
            (point, index) => (
              <g key={index}>
                <circle
                  cx={point.x}
                  cy={point.y}
                  r="5"
                  fill="#ffffff"
                  stroke="#f59e0b"
                  strokeWidth="3"
                >
                  <title>
                    {`${point.time}: ${point.value.toFixed(
                      1
                    )} °C`}
                  </title>
                </circle>

                {(index === 0 ||
                  index ===
                    points.length - 1 ||
                  index % 4 === 0) && (
                  <text
                    x={point.x}
                    y={
                      height -
                      padding.bottom +
                      25
                    }
                    fill="#94a3b8"
                    fontSize="11"
                    textAnchor="middle"
                  >
                    {point.time}
                  </text>
                )}
              </g>
            )
          )}
        </svg>

      </div>

      <div className="temperature-legend">

        <span className="temperature-normal">
          Normal: below 100°C
        </span>

        <span className="temperature-warning">
          Warning: 100°C to 110°C
        </span>

        <span className="temperature-critical">
          Critical: above 110°C
        </span>

      </div>

    </div>
  );
}