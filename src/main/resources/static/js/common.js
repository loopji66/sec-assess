// ===== 공통 Toast =====
function showToast(message, type = "info") {

    let toast = document.getElementById("toast");

    // 없으면 생성
    if (!toast) {
        toast = document.createElement("div");
        toast.id = "toast";
        document.body.appendChild(toast);
    }

    toast.textContent = message;
    toast.className = `toast ${type}`;

    // 보여주기
    setTimeout(() => {
        toast.classList.add("show");
    }, 10);

    // 사라지기
    setTimeout(() => {
        toast.classList.remove("show");
    }, 2500);
}