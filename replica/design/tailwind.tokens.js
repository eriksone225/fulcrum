/**
 * Tailwind theme mapping for RemotePad.
 * Imports CSS custom properties from tokens.css so components never hardcode hex values.
 */
module.exports = {
  theme: {
    extend: {
      colors: {
        bg: "var(--color-bg)",
        surface: "var(--color-surface)",
        "surface-elevated": "var(--color-surface-elevated)",
        border: "var(--color-border)",
        "border-input": "var(--color-border-input)",
        text: "var(--color-text)",
        "text-muted": "var(--color-text-muted)",
        accent: "var(--color-accent)",
        "on-accent": "var(--color-on-accent)",
        danger: "var(--color-danger)",
        "on-danger": "var(--color-on-danger)",
        success: "var(--color-success)",
        "on-success": "var(--color-on-success)",
        warning: "var(--color-warning)",
        "on-warning": "var(--color-on-warning)",
        "pad-canvas": "var(--color-pad-canvas)",
        "pad-control": "var(--color-pad-control)",
        "pad-control-active": "var(--color-pad-control-active)",
        "pad-stroke": "var(--color-pad-stroke)",
        "qr-bg": "var(--color-qr-bg)",
        "qr-fg": "var(--color-qr-fg)",
        "btn-a": "var(--color-btn-a)",
        "btn-b": "var(--color-btn-b)",
        "btn-x": "var(--color-btn-x)",
        "btn-y": "var(--color-btn-y)",
        "slot-1": "var(--color-slot-1)",
        "slot-2": "var(--color-slot-2)",
        "slot-3": "var(--color-slot-3)",
        "slot-4": "var(--color-slot-4)"
      },
      fontFamily: {
        sans: ["var(--font-sans)"],
        mono: ["var(--font-mono)"]
      },
      fontSize: {
        xs: ["var(--text-xs-size)", { lineHeight: "var(--text-xs-line)", fontWeight: "500" }],
        sm: ["var(--text-sm-size)", { lineHeight: "var(--text-sm-line)", fontWeight: "400" }],
        base: ["var(--text-base-size)", { lineHeight: "var(--text-base-line)", fontWeight: "400" }],
        lg: ["var(--text-lg-size)", { lineHeight: "var(--text-lg-line)", fontWeight: "600" }],
        xl: ["var(--text-xl-size)", { lineHeight: "var(--text-xl-line)", fontWeight: "700" }],
        display: ["var(--text-display-size)", { lineHeight: "var(--text-display-line)", fontWeight: "700" }]
      },
      spacing: {
        0: "var(--space-0)",
        1: "var(--space-1)",
        2: "var(--space-2)",
        3: "var(--space-3)",
        4: "var(--space-4)",
        5: "var(--space-5)",
        6: "var(--space-6)",
        7: "var(--space-7)",
        8: "var(--space-8)"
      },
      borderRadius: {
        sm: "var(--radius-sm)",
        md: "var(--radius-md)",
        lg: "var(--radius-lg)",
        pill: "var(--radius-pill)"
      },
      boxShadow: {
        card: "var(--shadow-card)",
        pop: "var(--shadow-pop)",
        control: "var(--shadow-control)"
      },
      transitionDuration: {
        fast: "var(--motion-fast)",
        base: "var(--motion-base)"
      },
      transitionTimingFunction: {
        ease: "var(--motion-ease)"
      }
    }
  }
};
