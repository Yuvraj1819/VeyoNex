export default function MaintenancePanel({
  recommendations
}) {

  return (
    <div className="card">

      <h3>
        Maintenance Recommendations
      </h3>

      {recommendations.length === 0 ? (

        <p>No Recommendations</p>

      ) : (

        recommendations.map((item) => (

          <div
            key={item.id}
            style={{
              marginBottom: "10px"
            }}
          >
            <strong>
              {item.recommendation}
            </strong>

            <p>
              {item.reason}
            </p>

          </div>
        ))
      )}

    </div>
  );
}