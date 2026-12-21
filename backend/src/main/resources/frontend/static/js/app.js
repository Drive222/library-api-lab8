document.addEventListener("htmx:configRequest", function (event) {
  const token = document.querySelector('meta[name="_csrf"]')?.content;
  const header = document.querySelector('meta[name="_csrf_header"]')?.content;
  if (token && header) event.detail.headers[header] = token;
});
document.addEventListener("DOMContentLoaded", () => {
  if (!window.StompJs || !document.getElementById("loanTable")) return;
  const client = new StompJs.Client({ brokerURL: (location.protocol === "https:" ? "wss://" : "ws://") + location.host + "/ws",
    reconnectDelay: 5000 });
  client.onConnect = () => client.subscribe("/topic/loans", () => {
    htmx.ajax("GET", "/loans", {target: "#loanTable", swap: "outerHTML", headers: {"HX-Request":"true"}});
  });
  client.activate();
});
