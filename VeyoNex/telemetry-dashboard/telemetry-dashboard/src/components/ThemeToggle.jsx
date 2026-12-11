export default function ThemeToggle() {

  const toggleTheme = () => {

    const currentTheme =
      document.documentElement.getAttribute(
        "data-theme"
      ) || "dark";

    const nextTheme =
      currentTheme === "dark"
        ? "light"
        : "dark";

    document.documentElement.setAttribute(
      "data-theme",
      nextTheme
    );

    localStorage.setItem(
      "theme",
      nextTheme
    );
  };

  const currentTheme =
    document.documentElement.getAttribute(
      "data-theme"
    ) || "dark";

  return (

    <button
      className="theme-toggle-button"
      onClick={toggleTheme}
    >
      {currentTheme === "dark"
        ? "☀ Light"
        : "🌙 Dark"}
    </button>

  );
}