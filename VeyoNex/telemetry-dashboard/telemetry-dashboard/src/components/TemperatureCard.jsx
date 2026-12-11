export default function TemperatureCard({ temp }) {
  return (
    <div className="card">
      <h3>Engine Temp</h3>
      <h1>{temp}°C</h1>
    </div>
  );
}