// 알림만 담당한다. 로그인이 필요한 화면이 기기에 남지 않도록 캐시는 하지 않는다.
self.addEventListener("install", () => self.skipWaiting());
self.addEventListener("activate", (event) => event.waitUntil(self.clients.claim()));

self.addEventListener("push", (event) => {
  let message = {};
  try {
    message = event.data?.json() ?? {};
  } catch {
    // 내용을 읽지 못해도 알림은 보여야 한다
  }
  event.waitUntil(
    self.registration.showNotification(message.title ?? "이번엔 나다", {
      body: message.body ?? "추첨 결과를 확인해 보세요.",
      icon: "/icons/icon-192.png",
    }),
  );
});

self.addEventListener("notificationclick", (event) => {
  event.notification.close();
  event.waitUntil(self.clients.openWindow("/history"));
});
