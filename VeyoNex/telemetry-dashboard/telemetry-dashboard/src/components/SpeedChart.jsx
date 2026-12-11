export default function SpeedChart({
  data = []
}) {
  const chartData = data
    .map((item) => ({
      time: item.time || "",
      value: Number(item.speed) || 0
    }))
    .slice(-20);

  return (
    <TelemetryLineChart
      title="Speed History"
      subtitle="Live vehicle speed trend"
      unit="km/h"
      data={chartData}
      lineColor="#4ade80"
      minimumValue={0}
    />
  );
}

function TelemetryLineChart({
  title,
  subtitle,
  unit,
  data,
  lineColor,
  minimumValue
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

  if (data.length === 0) {
    return (
      <div className="card telemetry-chart-card">
        <div className="chart-heading">
          <div>
            <h3>{title}</h3>
            <p>{subtitle}</p>
          </div>

          <span className="speed-chart-unit">
            {unit}
          </span>
        </div>

        <p className="chart-empty">
          No speed data available.
        </p>
      </div>
    );
  }

  const values =
    data.map((item) => item.value);

  const dataMaximum =
    Math.max(...values, minimumValue + 10);

  const maximumValue =
    Math.ceil(dataMaximum / 10) * 10;

  const minimum =
    minimumValue;

  const valueRange =
    Math.max(maximumValue - minimum, 1);

  const points =
    data.map((item, index) => {
      const denominator =
        Math.max(data.length - 1, 1);

      const x =
        padding.left +
        (index / denominator) *
          chartWidth;

      const y =
        padding.top +
        chartHeight -
        ((item.value - minimum) /
          valueRange) *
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

  const gridLines =
    Array.from(
      { length: 5 },
      (_, index) => {
        const ratio = index / 4;

        return {
          y:
            padding.top +
            ratio * chartHeight,

          value:
            maximumValue -
            ratio * valueRange
        };
      }
    );

  return (
    <div className="card telemetry-chart-card">

      <div className="chart-heading">
        <div>
          <h3>{title}</h3>
          <p>{subtitle}</p>
        </div>

        <span className="speed-chart-unit">
          {unit}
        </span>
      </div>

      <div className="svg-chart-container">

        <svg
          className="telemetry-svg-chart"
          viewBox={`0 0 ${width} ${height}`}
          preserveAspectRatio="none"
          role="img"
          aria-label={`${title} chart`}
        >
          {gridLines.map(
            (gridLine, index) => (
              <g key={index}>
                <line
                  x1={padding.left}
                  y1={gridLine.y}
                  x2={
                    width -
                    padding.right
                  }
                  y2={gridLine.y}
                  stroke="#334155"
                  strokeWidth="1"
                  strokeDasharray="5 5"
                />

                <text
                  x={padding.left - 12}
                  y={gridLine.y + 4}
                  fill="#94a3b8"
                  fontSize="12"
                  textAnchor="end"
                >
                  {gridLine.value.toFixed(0)}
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
            stroke={lineColor}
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
                  stroke={lineColor}
                  strokeWidth="3"
                >
                  <title>
                    {`${point.time}: ${point.value.toFixed(
                      1
                    )} ${unit}`}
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

    </div>
  );
}