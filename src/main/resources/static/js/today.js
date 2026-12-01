document.addEventListener("DOMContentLoaded", function () {
    setTodayView();
    fetchTodayPlans();
});

let currentPlanNo = null;
let currentPlan = null;


function setTodayView() {
    const today = new Date();

    const monthNames = [
        "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
        "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"
    ];

    const dayNames = [
        "일요일", "월요일", "화요일", "수요일",
        "목요일", "금요일", "토요일"
    ];

    document.getElementById("today_month").textContent =
        monthNames[today.getMonth()];

    document.getElementById("today_date").textContent =
        today.getDate();

    document.getElementById("today_full_date").textContent =
        `${today.getFullYear()}년 ${today.getMonth() + 1}월 ${today.getDate()}일`;

    document.getElementById("today_day").textContent =
        dayNames[today.getDay()];
}

async function fetchTodayPlans() {
    try {
        const response = await fetch("/planner/today/plans", {
            method: "GET",
            headers: {
                "Content-Type": "application/json; charset=utf-8"
            }
        });

        if (!response.ok) {
            throw new Error("Network response was not ok");
        }

        const data = await response.json();
        const plans = data.plans;

        renderTodayPlans(plans);

    } catch (error) {
        console.log("fetchTodayPlans() ERROR", error);
    }
}

function renderTodayPlans(plans) {
    const list = document.getElementById("today_schedule_list");
    const emptyArea = document.getElementById("empty_area");

    list.innerHTML = "";

    if (!plans || plans.length === 0) {
        emptyArea.style.display = "block";
        return;
    }

    emptyArea.style.display = "none";

    plans.forEach(plan => {
        const item = document.createElement("div");
        item.className = "schedule_item";

        item.innerHTML = `
            <div class="schedule_content">
                <h4>${plan.title}</h4>
                <p>${plan.body}</p>
            </div>

            <button type="button"
                    class="detail_btn"
                    onclick="openTodayDetailModal(${plan.no})">
                보기
            </button>
        `;

        list.appendChild(item);
    });
}

function openTodayWriteModal() {
    document.getElementById("today_modal")
        .classList.add("show");
}

function closeTodayWriteModal() {
    document.getElementById("today_modal")
        .classList.remove("show");
}

async function writeTodayPlan() {

    const today = new Date();

    const title =
        document.getElementById("today_title").value;

    const body =
        document.getElementById("today_body").value;

    const file =
        document.getElementById("today_file").files[0];

    if (!title.trim()) {
        alert("제목을 입력하세요.");
        return;
    }

    let formData = new FormData();

    formData.append("year", today.getFullYear());
    formData.append("month", today.getMonth() + 1);
    formData.append("date", today.getDate());

    formData.append("title", title);
    formData.append("body", body);

    if (file) {
        formData.append("file", file);
    }

    try {

        const response = await fetch("/planner/plan", {
            method: "POST",
            body: formData
        });

        if (!response.ok) {
            throw new Error("등록 실패");
        }

        alert("오늘 일정이 등록되었습니다.");

        closeTodayWriteModal();

        fetchTodayPlans();

    } catch (error) {

        console.log(error);

        alert("일정 등록 실패");

    }

}

async function openTodayDetailModal(planNo) {

    currentPlanNo = planNo;

    try {

        const response = await fetch(`/planner/plan?no=${planNo}`);

        if (!response.ok) {
            throw new Error("조회 실패");
        }

        const data = await response.json();

        const plan = data.plan;

        currentPlan = plan;

        document.getElementById("detail_title").value =
            plan.title;

        document.getElementById("detail_body").value =
            plan.body;

        const img =
            document.getElementById("detail_img");

        if (plan.img_name) {

            img.src =
                `/planUploadImg/${plan.ori_owner_id}/${plan.img_name}`;

            img.style.display = "block";

        } else {

            img.style.display = "none";

        }

        document.getElementById("today_detail_modal")
            .classList.add("show");

    } catch (error) {

        console.log(error);

        alert("일정 조회 실패");

    }

}

function closeTodayDetailModal() {

    document.getElementById("today_detail_modal")
        .classList.remove("show");

}

async function modifyTodayPlan() {

    const title = document.getElementById("detail_title").value;
    const body = document.getElementById("detail_body").value;

    let formData = new FormData();

    formData.append("year", currentPlan.year);
    formData.append("month", currentPlan.month);
    formData.append("date", currentPlan.date);
    formData.append("title", title);
    formData.append("body", body);

    try {
        const response = await fetch(`/planner/plan/${currentPlanNo}`, {
            method: "PUT",
            body: formData
        });

        if (!response.ok) {
            throw new Error("수정 실패");
        }

        alert("수정 완료");

        closeTodayDetailModal();
        fetchTodayPlans();

    } catch (error) {
        console.log(error);
        alert("수정 실패");
    }
}

async function removeTodayPlan() {

    if (!confirm("일정을 삭제하시겠습니까?")) {
        return;
    }

    try {
        const response = await fetch(`/planner/plan/${currentPlanNo}`, {
            method: "DELETE"
        });

        if (!response.ok) {
            throw new Error("삭제 실패");
        }

        alert("삭제 완료");

        closeTodayDetailModal();
        fetchTodayPlans();

    } catch (error) {
        console.log(error);
        alert("삭제 실패");
    }
}