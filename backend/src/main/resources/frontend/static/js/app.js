document.addEventListener("htmx:configRequest", function (event) {
  const token = document.querySelector('meta[name="_csrf"]')?.content;
  const header = document.querySelector('meta[name="_csrf_header"]')?.content;
  if (token && header) event.detail.headers[header] = token;
});
document.addEventListener("DOMContentLoaded", () => {
  if (!window.StompJs) return;
  const loanTable = document.getElementById("loanTable");
  const notificationHost = document.getElementById("readerNotifications");
  if (!loanTable && !notificationHost) return;
  const client = new StompJs.Client({ brokerURL: (location.protocol === "https:" ? "wss://" : "ws://") + location.host + "/ws",
    reconnectDelay: 5000 });
  client.onConnect = () => {
    if (loanTable) client.subscribe("/topic/loans", () => {
      htmx.ajax("GET", "/loans", {target: "#loanTable", swap: "outerHTML", headers: {"HX-Request":"true"}});
    });
    if (notificationHost) client.subscribe("/user/queue/notifications", frame => {
      let notification;
      try { notification = JSON.parse(frame.body); } catch { notification = { message: frame.body }; }
      const toast = document.createElement("div");
      toast.className = "reader-notification";
      toast.textContent = notification.message || "Скоро нужно вернуть книгу";
      notificationHost.replaceChildren(toast);
      window.setTimeout(() => toast.remove(), 10000);
    });
  };
  client.activate();
});
