export default function CarSpeedometer({
  speed = 0,
  rpm = 0
}) {

  const speedAngle =
    (speed / 220) * 270 - 135;

  return (

    <div className="cluster-card">

      <div className="speed-cluster">

        <div className="speed-ring"></div>

        <div
          className="needle"
          style={{
            transform:
              `translateX(-50%)
               rotate(${speedAngle}deg)`
          }}
        />
        <div className="needle-center" />

        <div className="cluster-center">

          <div className="speed-value">
            {Math.round(speed)}
          </div>

          <div className="speed-unit">
            km/h
          </div>

          <div className="rpm-value">
            RPM: {rpm}
          </div>

        </div>

        {[0,20,40,60,80,100,120,140,160,180,200,220]
          .map(value => {

            const angle =
              (value / 220) * 270 - 135;

            return (

              <div
                key={value}
                className="speed-mark"
                style={{
                  transform:
                    `rotate(${angle}deg)
                     translateY(-35px)`
                }}
              >

                <span
                  style={{
                    transform:
                      `rotate(${-angle}deg)`
                  }}
                >
                  {value}
                </span>

              </div>
            );
          })}
      </div>

    </div>
  );
}