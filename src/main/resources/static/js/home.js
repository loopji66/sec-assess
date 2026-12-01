document.addEventListener("DOMContentLoaded", function () {
    setHomeTodayDate();
    fetchHomeTodayPlans();
});

function setHomeTodayDate() {
    const today = new Date();

    document.getElementById("home_today_date").textContent =
        `${today.getMonth() + 1}월 ${today.getDate()}일`;
}

async function fetchHomeTodayPlans() {
    const list = document.getElementById("home_today_list");

    if (!list) return;

    try {
        const response = await fetch("/planner/today/plans");

        if (!response.ok) {
            throw new Error("오늘 일정 조회 실패");
        }

        const data = await response.json();
        const plans = data.plans;

        list.innerHTML = "";

        if (!plans || plans.length === 0) {
            list.innerHTML = `
                <li>
                    <span class="task">오늘 등록된 일정이 없습니다.</span>
                </li>
            `;
            return;
        }

        plans.slice(0, 3).forEach(plan => {
            list.innerHTML += `
                <li>
                    <span class="task">${plan.title}</span>
                </li>
            `;
        });

    } catch (error) {
        console.log(error);
    }
}