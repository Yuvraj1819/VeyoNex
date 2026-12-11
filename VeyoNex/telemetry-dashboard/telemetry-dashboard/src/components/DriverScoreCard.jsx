export default function DriverScoreCard({
  score,
  overspeed,
  harshBraking,
  acceleration
}) {

  return (

    <div className="card">

      <h3>Driver Score</h3>

      <h1>{score}</h1>

      <p>
        Overspeed: {overspeed}
      </p>

      <p>
        Harsh Braking: {harshBraking}
      </p>

      <p>
        Rapid Acceleration: {acceleration}
      </p>

    </div>
  );
}