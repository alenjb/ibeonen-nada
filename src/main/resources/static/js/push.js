const toggle = document.getElementById("push-toggle");
const status = document.getElementById("push-status");
const publicKey = toggle.dataset.publicKey;

const supported = "serviceWorker" in navigator && "PushManager" in window && "Notification" in window;

function show(text) {
  status.textContent = text;
  status.hidden = !text;
}

async function post(path, values) {
  const body = new URLSearchParams(values);
  body.set("_csrf", document.querySelector("input[name=_csrf]").value);
  const response = await fetch(path, { method: "POST", body });
  // 세션이 끝났으면 로그인 화면으로 넘어간다
  if (response.redirected) location.href = "/login?expired";
  if (!response.ok || response.redirected) throw new Error(`HTTP ${response.status}`);
  return response;
}

function decodeKey(base64Url) {
  const binary = atob(base64Url.replace(/-/g, "+").replace(/_/g, "/"));
  return Uint8Array.from(binary, (char) => char.charCodeAt(0));
}

async function currentSubscription() {
  const registration = await navigator.serviceWorker.getRegistration("/");
  return registration ? registration.pushManager.getSubscription() : null;
}

async function turnOn() {
  if ((await Notification.requestPermission()) !== "granted") {
    show("브라우저 설정에서 이 사이트의 알림을 허용해 주세요.");
    return false;
  }
  await navigator.serviceWorker.register("/sw.js");
  const registration = await navigator.serviceWorker.ready;
  // 서버 키가 바뀌었을 수 있으므로 항상 새로 구독한다
  await (await registration.pushManager.getSubscription())?.unsubscribe();
  const subscription = await registration.pushManager.subscribe({
    userVisibleOnly: true,
    applicationServerKey: decodeKey(publicKey),
  });
  const { endpoint, keys } = subscription.toJSON();
  await post("/settings/push", { endpoint, p256dh: keys.p256dh, auth: keys.auth });
  show("이 기기로 알림을 보내 드릴게요.");
  return true;
}

async function turnOff() {
  const subscription = await currentSubscription();
  if (subscription) {
    await post("/settings/push/delete", { endpoint: subscription.endpoint });
    await subscription.unsubscribe();
  }
  show("이 기기의 알림을 껐어요.");
  return false;
}

toggle.addEventListener("change", async () => {
  const wanted = toggle.checked;
  toggle.disabled = true;
  try {
    toggle.checked = wanted ? await turnOn() : await turnOff();
  } catch (error) {
    console.error(error);
    toggle.checked = !wanted;
    show("알림 설정을 바꾸지 못했어요. 잠시 후 다시 시도해 주세요.");
  }
  toggle.disabled = false;
});

async function initialize() {
  if (!publicKey) return show("지금은 서버가 설정되지 않아 켤 수 없어요.");
  if (!supported) return show("이 브라우저에서는 켤 수 없어요. 아이폰은 홈 화면에 추가한 뒤 켜 주세요.");
  const subscription = await currentSubscription();
  if (subscription) {
    const response = await post("/settings/push/status", { endpoint: subscription.endpoint });
    toggle.checked = await response.json();
  }
  toggle.disabled = false;
}
initialize().catch((error) => {
  console.error(error);
  show("알림 상태를 확인하지 못했어요.");
});
