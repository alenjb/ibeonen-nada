// 스위치를 끄면 따로 버튼을 누르지 않아도 저장된 값을 바로 지운다.
for (const form of document.querySelectorAll("form[data-saved]")) {
  form.querySelector(".switch").addEventListener("change", (event) => {
    if (!event.target.checked && form.dataset.saved === "true") form.submit();
  });
}
