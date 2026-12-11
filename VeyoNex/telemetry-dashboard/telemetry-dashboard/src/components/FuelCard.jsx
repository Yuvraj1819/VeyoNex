export default function FuelCard({ fuel }) {
  return (
    <div className="card">
      <h3>Fuel Level</h3>
      <h1>{fuel}%</h1>
    </div>
  );
}
