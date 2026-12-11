import GaugeComponent from "react-gauge-component";

export default function SpeedometerCard({
  speed
}) {

  return (

    <div className="card speedometer-card">

      <h3>
        Current Speed
      </h3>

      <GaugeComponent
        type="radial"

        value={speed}

        minValue={0}
        maxValue={220}

        arc={{
          subArcs: [
            {
              limit: 80,
              color: "#00c3ff"
            },
            {
              limit: 140,
              color: "#3b82f6"
            },
            {
              limit: 220,
              color: "#ef4444"
            }
          ],

          width: 0.25,

          padding: 0.01
        }}

        pointer={{
          elastic: true,

          animationDelay: 0,

          color: "#ffffff",

          width: 12,

          length: 0.75
        }}

        labels={{
          valueLabel: {
            style: {
              fill: "#ffffff",
              fontSize: "32px",
              fontWeight: "bold"
            },

            formatTextValue:
              value => `${value} km/h`
          }
        }}
      />

    </div>
  );
}