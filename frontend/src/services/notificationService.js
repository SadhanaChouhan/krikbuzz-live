const PREF_KEY = "krikbuzz_wicket_alerts";

const notificationService = {
  isSupported() {
    return typeof window !== "undefined" && "Notification" in window;
  },

  getPermission() {
    if (!this.isSupported()) return "unsupported";
    return Notification.permission;
  },

  isEnabled() {
    if (!this.isSupported()) return false;
    return (
      Notification.permission === "granted" &&
      localStorage.getItem(PREF_KEY) === "true"
    );
  },

  async enable() {
    if (!this.isSupported()) {
      throw new Error("Push notifications are not supported in this browser.");
    }

    let permission = Notification.permission;
    if (permission === "default") {
      permission = await Notification.requestPermission();
    }

    if (permission !== "granted") {
      localStorage.setItem(PREF_KEY, "false");
      throw new Error(
        "Notification permission was denied. Enable notifications in browser settings."
      );
    }

    localStorage.setItem(PREF_KEY, "true");
    return true;
  },

  disable() {
    localStorage.setItem(PREF_KEY, "false");
  },

  async notifyWicket(ball) {
    if (!ball?.wicket || !this.isEnabled()) {
      return;
    }

    const title = `🏏 WICKET! Over ${ball.overNumber}.${ball.ballNumber}`;
    const body =
      ball.batter && ball.bowler
        ? `${ball.batter} dismissed by ${ball.bowler}. ${ball.commentary || ""}`.trim()
        : ball.commentary || "A wicket has fallen!";

    const options = {
      body,
      icon: "/favicon.svg",
      badge: "/favicon.svg",
      tag: `krikbuzz-wicket-${ball.seq}`,
      renotify: false,
    };

    try {
      if ("serviceWorker" in navigator) {
        const registration = await navigator.serviceWorker.ready;
        if (registration?.showNotification) {
          await registration.showNotification(title, options);
          return;
        }
      }
      new Notification(title, options);
    } catch (error) {
      console.warn("Unable to display wicket notification:", error);
    }
  },
};

export default notificationService;
