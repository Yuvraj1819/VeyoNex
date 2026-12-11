export default function SpeedCard({ speed }) {
  return (
    <div className="card">
      <h3>Speed</h3>
      <h1>{speed} km/h</h1>
    </div>
  );
}