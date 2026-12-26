// 저장을 끄면 따로 버튼을 누르지 않아도 저장된 비밀번호를 바로 지운다.
const form = document.getElementById("credential-form");
document.getElementById("save-credential").addEventListener("change", (event) => {
  if (!event.target.checked && form.dataset.saved === "true") form.submit();
});
