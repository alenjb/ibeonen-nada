const MAX_PICKS = 5;
const PRICE = 1000;

const count = document.getElementById("game-count");
const less = document.getElementById("count-less");
const more = document.getElementById("count-more");

function updateStepper() {
  less.disabled = Number(count.value) <= Number(count.min);
  more.disabled = Number(count.value) >= Number(count.max);
}
function step(amount) {
  const next = Number(count.value) + amount;
  count.value = Math.min(Number(count.max), Math.max(Number(count.min), next));
  updateStepper();
}
less.addEventListener("click", () => step(-1));
more.addEventListener("click", () => step(1));
count.addEventListener("input", updateStepper);
updateStepper();

const games = document.getElementById("games");
if (games) {
  const boxes = [...games.querySelectorAll("input[type=checkbox]")];
  const updateSelection = () => {
    const picked = boxes.filter((box) => box.checked).length;
    boxes.forEach((box) => (box.disabled = !box.checked && picked >= MAX_PICKS));
    document.getElementById("register-picked").disabled = picked === 0;
    document.getElementById("picked-count").textContent = picked;
    document.getElementById("picked-total").textContent = `${(picked * PRICE).toLocaleString("ko-KR")}원`;
  };
  games.addEventListener("change", updateSelection);
  updateSelection();
}
