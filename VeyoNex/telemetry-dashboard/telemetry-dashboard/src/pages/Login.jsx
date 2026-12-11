import { useState } from "react";
import { useNavigate } from "react-router-dom";
import api from "../api/api";

import carImage from "../assets/car1.png";

export default function Login() {

  const navigate = useNavigate();

  const [username, setUsername] =
    useState("");

  const [password, setPassword] =
    useState("");

  const login = async () => {

    try {

      const res = await api.post(
        "/api/auth/login",
        {
          username,
          password
        }
      );

      const user = res.data;

      if (!user) {

        alert("Invalid credentials");
        return;
      }

      localStorage.setItem(
        "token",
        user.token
      );

      localStorage.setItem(
        "user",
        JSON.stringify(user)
      );

      if (user.role === "ADMIN") {

        navigate("/admin");

      } else {

        navigate("/driver");
      }

    } catch (error) {

      console.error(error);

      alert(
        error.response?.data?.message ||
        error.response?.data ||
        "Invalid username or password"
      );
    }
  };

  return (

    <div className="auth-page">
      
      <div className="auth-hero">
        <img
          src={carImage}
          alt="Car"
          className="hero-car" />



        <h1>
          VeyoNex
        </h1>

        <p>
          Real-Time Fleet Monitoring
          & Analytics
        </p>

        <div className="road"></div>

      </div>

      <div className="auth-container">

        <div className="auth-card">

          <h2>
            Welcome Back
          </h2>

          <p>
            Sign in to access your dashboard
          </p>

          <input
            placeholder="Username"
            value={username}
            onChange={(e) =>
              setUsername(
                e.target.value
              )
            }
          />

          <input
            type="password"
            placeholder="Password"
            value={password}
            onChange={(e) =>
              setPassword(
                e.target.value
              )
            }
          />

          <button
            onClick={login}
          >
            Login
          </button>

          <button
            className="register-btn"
            onClick={() =>
              navigate("/register")
            }
          >
            Create Account
          </button>

        </div>

      </div>

    </div>
  );
}

