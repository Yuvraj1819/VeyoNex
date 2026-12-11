import { useState } from "react";
import {
  Link,
  useNavigate
} from "react-router-dom";

import api from "../api/api";
import carImage from "../assets/car1.png";

export default function Register() {

  const navigate = useNavigate();

  const [form, setForm] = useState({
    username: "",
    password: "",
    fullName: "",
    email: "",
    licenseNumber: ""
  });

  const [submitting, setSubmitting] =
    useState(false);

  const updateField = (event) => {

    const {
      name,
      value
    } = event.target;

    setForm((currentForm) => ({
      ...currentForm,
      [name]: value

    }));
  };

  const register = async (event) => {

    event.preventDefault();

    if (
      !form.fullName.trim() ||
      !form.email.trim() ||
      !form.username.trim() ||
      !form.password.trim() ||
      !form.licenseNumber.trim()
    ) {
      alert(
        "Please fill in all registration fields."
      );

      return;
    }

    try {

      setSubmitting(true);

      const response =
        await api.post(
          "/api/auth/register",
          {
            fullName:
              form.fullName.trim(),

            email:
              form.email.trim(),

            username:
              form.username.trim(),

            password:
              form.password,

            licenseNumber:
              form.licenseNumber
                .trim()
                .toUpperCase()
          }
        );

      alert(
        response.data ||
        "Registration submitted successfully. " +
        "Please wait for administrator approval."
      );

      navigate("/");

    } catch (error) {

      console.error(
        "Registration failed:",
        error
      );

      const errorMessage =
        typeof error.response?.data ===
          "string"
          ? error.response.data
          : error.response?.data?.message;

      alert(
        errorMessage ||
        "Registration failed. Please try again."
      );

    } finally {

      setSubmitting(false);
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
          Join The Fleet
        </h1>

        <p>
          VeyoNex
        </p>

        <div className="road" />

      </div>

      <div className="auth-container">

        <form
          className="auth-card"
          onSubmit={register}
        >

          <h2>
            Driver Registration
          </h2>

          <input
            type="text"
            name="fullName"
            placeholder="Full Name"
            value={form.fullName}
            onChange={updateField}
            autoComplete="name"
            required
          />

          <input
            type="email"
            name="email"
            placeholder="Email"
            value={form.email}
            onChange={updateField}
            autoComplete="email"
            required
          />

          <input
            type="text"
            name="username"
            placeholder="Username"
            value={form.username}
            onChange={updateField}
            autoComplete="username"
            required
          />

          <input
            type="password"
            name="password"
            placeholder="Password"
            value={form.password}
            onChange={updateField}
            autoComplete="new-password"
            minLength={6}
            required
          />

          <input
            type="text"
            name="licenseNumber"
            placeholder="License Number"
            value={form.licenseNumber}
            onChange={updateField}
            required
          />

          <button
            type="submit"
            disabled={submitting}
          >
            {submitting
              ? "Submitting..."
              : "Submit Registration"}
          </button>

          {/* <div className="registration-note">

            <strong>
              Administrator Approval Required
            </strong>

            <p>
              Your account will remain pending
              until an administrator reviews it.
            </p>

          </div> */}

          <div className="auth-login-link">

            <span>
              Already have an account?
            </span>

            <Link to="/">
              Back to Login
            </Link>

          </div>

        </form>

      </div>

    </div>
  );
}