// ------------------ 현재 날짜 ------------------
let current_year;
let current_month;
let current_date;
let current_day;

document.addEventListener("DOMContentLoaded", function () {
    console.log('DOCUMENT READY!!');

    let today = new Date();

    setCurrentCalender(
        today.getFullYear(),
        today.getMonth(),
        today.getDate(),
        today.getDay()
    );

    setCurrentYearAndMonthSelectUI();
    addCalenderTr();
    fetchGetCurrentMonthPlans();
    initEvents();
    openPlanDetailFromQueryString();
});

// 현재 날짜 데이터 설정
function setCurrentCalender(year, month, date, day) {
    current_year = year;
    current_month = month;
    current_date = date;
    current_day = day;
}

// 현재 년/월 select UI 설정
function setCurrentYearAndMonthSelectUI() {
    document.querySelector('#section_wrap select[name="p_year"]').value = current_year;
    document.querySelector('#section_wrap select[name="p_month"]').value = current_month + 1;
}

// 달력 UI 생성
function addCalenderTr() {
    let startDay = new Date(current_year, current_month, 1).getDay();
    let endDate = new Date(current_year, current_month + 1, 0).getDate();

    let dates = [];
    let dateCnt = 1;

    for (let i = 0; i < 42; i++) {
        if (i < startDay || dateCnt > endDate) {
            dates[i] = 0;
        } else {
            dates[i] = dateCnt++;
        }
    }

    let tableBody = document.querySelector('#table_calender tbody');
    tableBody.innerHTML = '';

    let dateIndex = 0;

    for (let i = 0; i < 6; i++) {
        if (i >= 5 && dates[dateIndex] === 0) break;

        let tr = document.createElement('tr');

        for (let j = 0; j < 7; j++) {
            let td = document.createElement('td');

            if (dates[dateIndex] !== 0) {
                td.className = 'calendar_day';
                td.dataset.date = dates[dateIndex];

                let dateDiv = document.createElement('div');
                dateDiv.className = 'date day_num';
                dateDiv.textContent = dates[dateIndex];

                let planWrap = document.createElement('div');
                planWrap.className = 'plan_wrap';
                planWrap.id = `date_${dates[dateIndex]}`;

                let planList = document.createElement('ul');
                planList.className = 'plan';

                planWrap.appendChild(planList);

                td.appendChild(dateDiv);
                td.appendChild(planWrap);
            }

            tr.appendChild(td);
            dateIndex++;
        }

        tableBody.appendChild(tr);
    }
}

// 이벤트 핸들러 등록
function initEvents() {
    document.addEventListener('click', function (event) {

        // AI 요약
        if (event.target.matches('#ai_summary_btn')) {
            fetchAISummary();
            return;
        }

        if (event.target.matches('#write_plan input[value="RESET"]')) {

            document.querySelector(
                '#ai_summary_result'
            ).innerText = '';

            return;
        }

        // 이전 달
        if (event.target.matches('#section_wrap .btn_pre')) {
            event.preventDefault();
            setPreMonth();
            return;
        }

        // 다음 달
        if (event.target.matches('#section_wrap .btn_next')) {
            event.preventDefault();
            setNextMonth();
            return;
        }

        // 등록된 일정 클릭 → 상세/수정 모달 열기
        if (event.target.closest('#table_calender .plan_badge')) {
            event.preventDefault();
            event.stopPropagation();

            let planBadge = event.target.closest('.plan_badge');
            let planNo = planBadge.dataset.no;

            console.log('PLAN BADGE CLICKED!!', planNo);

            fetchGetPlan(planNo);
            return;
        }

        // 날짜칸 클릭 → 일정 등록 모달 열기
        if (event.target.closest('#table_calender td.calendar_day')) {
            let td = event.target.closest('td.calendar_day');

            showWritePlanView(
                current_year,
                current_month + 1,
                td.dataset.date
            );

            return;
        }

        // 일정 등록
        if (event.target.matches('#write_plan input[value="WRITE"]')) {
            let year = document.querySelector("#write_plan select[name='wp_year']").value;
            let month = document.querySelector("#write_plan select[name='wp_month']").value;
            let date = document.querySelector("#write_plan select[name='wp_date']").value;

            let titleInput = document.querySelector("#write_plan input[name='p_title']");
            let bodyInput = document.querySelector("#write_plan textarea[name='p_body']");
            let fileInput = document.querySelector("#write_plan input[name='p_file']");

            let title = titleInput.value.trim();
            let body = bodyInput.value.trim();
            let file = fileInput.files.length > 0 ? fileInput.files[0] : null;
            if (title === "") {
                alert("일정 제목을 입력하세요.");
                titleInput.focus();
                return;
            }

            if (body === "") {
                alert("일정 내용을 입력하세요.");
                bodyInput.focus();
                return;
            }

            fetchWritePlan(year, month, date, title, body, file);
        }

        // 일정 등록 취소
        if (event.target.matches('#write_plan input[value="CANCEL"]')) {
            hideWritePlanView();
            return;
        }

        // 일정 수정
        if (event.target.matches('#show_plan input[value="MODIFY"]')) {
            let year = document.querySelector('#show_plan select[name="dp_year"]').value;
            let month = document.querySelector('#show_plan select[name="dp_month"]').value;
            let date = document.querySelector('#show_plan select[name="dp_date"]').value;

            let title = document.querySelector('#show_plan input[name="p_title"]').value.trim();
            let body = document.querySelector('#show_plan textarea[name="p_body"]').value.trim();

            let no = event.target.dataset.no;

            let fileInput = document.querySelector('#show_plan input[name="p_file"]');
            let file = fileInput.files.length > 0 ? fileInput.files[0] : null;

            if (title === "") {
                alert("일정 제목을 입력하세요.");
                document.querySelector('#show_plan input[name="p_title"]').focus();
                return;
            }

            if (body === "") {
                alert("일정 내용을 입력하세요.");
                document.querySelector('#show_plan textarea[name="p_body"]').focus();
                return;
            }

            fetchModifyPlan(no, year, month, date, title, body, file);
            return;
        }

        // 일정 삭제
        if (event.target.matches('#show_plan input[value="DELETE"]')) {
            let no = event.target.dataset.no;

            if (!confirm("일정을 삭제하시겠습니까?")) {
                return;
            }

            fetchRemovePlan(no);
            return;
        }

        // 상세 모달 닫기
        if (event.target.matches('#show_plan input[value="CLOSE"]')) {
            hideDetailPlanView();
            return;
        }
    });

    document.addEventListener('change', function (event) {

        // 달력 년도 변경
        if (event.target.matches('#section_wrap select[name="p_year"]')) {
            setMonthBySelectChanged();
            return;
        }

        // 달력 월 변경
        if (event.target.matches('#section_wrap select[name="p_month"]')) {
            setMonthBySelectChanged();
            return;
        }

        // 등록 모달 년도 변경
        if (event.target.matches('#write_plan select[name="wp_year"]')) {
            let year = event.target.value;
            let month = document.querySelector('#write_plan select[name="wp_month"]').value;

            setSelectDateOptions(year, month, 'wp_date');
            return;
        }

        // 등록 모달 월 변경
        if (event.target.matches('#write_plan select[name="wp_month"]')) {
            let year = document.querySelector('#write_plan select[name="wp_year"]').value;
            let month = event.target.value;

            setSelectDateOptions(year, month, 'wp_date');
            return;
        }

        // 상세 모달 년도 변경
        if (event.target.matches('#show_plan select[name="dp_year"]')) {
            let year = event.target.value;
            let month = document.querySelector('#show_plan select[name="dp_month"]').value;

            setSelectDateOptions(year, month, 'dp_date');
            return;
        }

        // 상세 모달 월 변경
        if (event.target.matches('#show_plan select[name="dp_month"]')) {
            let year = document.querySelector('#show_plan select[name="dp_year"]').value;
            let month = event.target.value;

            setSelectDateOptions(year, month, 'dp_date');
            return;
        }
    });
}

// 이전 달
function setPreMonth() {
    let yearSelect = document.querySelector('select[name="p_year"]');
    let monthSelect = document.querySelector('select[name="p_month"]');

    if (Number(yearSelect.value) === 2025 && Number(monthSelect.value) === 1) {
        alert("2025년 1월 이전은 설정할 수 없습니다.");
        return;
    }

    let temp_year = current_year;
    let temp_month = current_month - 1;

    if (temp_month < 0) {
        temp_year -= 1;
        temp_month = 11;
    }

    let preCalender = new Date(temp_year, temp_month, 1);

    setCurrentCalender(
        preCalender.getFullYear(),
        preCalender.getMonth(),
        preCalender.getDate(),
        preCalender.getDay()
    );

    refreshCalendar();
}

// 다음 달
function setNextMonth() {
    let yearSelect = document.querySelector('select[name="p_year"]');
    let monthSelect = document.querySelector('select[name="p_month"]');

    if (Number(yearSelect.value) === 2030 && Number(monthSelect.value) === 12) {
        alert("2030년 12월 이후는 설정할 수 없습니다.");
        return;
    }

    let temp_year = current_year;
    let temp_month = current_month + 1;

    if (temp_month > 11) {
        temp_year += 1;
        temp_month = 0;
    }

    let nextCalender = new Date(temp_year, temp_month, 1);

    setCurrentCalender(
        nextCalender.getFullYear(),
        nextCalender.getMonth(),
        nextCalender.getDate(),
        nextCalender.getDay()
    );

    refreshCalendar();
}

// 달력 새로고침
function refreshCalendar() {
    setCurrentYearAndMonthSelectUI();
    removeCalenderTr();
    addCalenderTr();
    fetchGetCurrentMonthPlans();
}

// 달력 tr 삭제
function removeCalenderTr() {
    let tbody = document.querySelector("#table_calender tbody");
    tbody.innerHTML = '';
}

// select 변경으로 월 변경
function setMonthBySelectChanged() {
    let temp_year = document.querySelector('select[name="p_year"]').value;
    let temp_month = document.querySelector('select[name="p_month"]').value - 1;

    let selectedCalender = new Date(temp_year, temp_month, 1);

    setCurrentCalender(
        selectedCalender.getFullYear(),
        selectedCalender.getMonth(),
        selectedCalender.getDate(),
        selectedCalender.getDay()
    );

    removeCalenderTr();
    addCalenderTr();
    fetchGetCurrentMonthPlans();
}

// 등록 모달 열기
function showWritePlanView(year, month, date) {
    document.querySelector('#write_plan select[name="wp_year"]').value = year;
    document.querySelector('#write_plan select[name="wp_month"]').value = month;

    setSelectDateOptions(year, month, 'wp_date');
    document.querySelector('#write_plan select[name="wp_date"]').value = date;

    document.querySelector('#write_plan').style.display = 'block';
}

// 등록 모달 닫기
function hideWritePlanView() {
    document.querySelector('#write_plan input[name="p_title"]').value = '';
    document.querySelector('#write_plan textarea[name="p_body"]').value = '';
    document.querySelector('#write_plan input[name="p_file"]').value = '';
    document.querySelector('#ai_summary_result').innerText = '';
    document.querySelector('#write_plan').style.display = 'none';
}

// 일 select 옵션 생성
function setSelectDateOptions(year, month, select_name) {
    let last = new Date(year, month, 0);
    let selectElement = document.querySelector('select[name="' + select_name + '"]');

    selectElement.innerHTML = '';

    for (let i = 1; i <= last.getDate(); i++) {
        let option = document.createElement('option');
        option.value = i;
        option.textContent = i;
        selectElement.appendChild(option);
    }
}

// 상세/수정 모달 열기
function showDetailPlanView(plan) {
    const showPlan = document.querySelector("#show_plan");

    showPlan.querySelector('select[name="dp_year"]').value = plan.year;
    showPlan.querySelector('select[name="dp_month"]').value = plan.month;

    setSelectDateOptions(plan.year, plan.month, "dp_date");
    showPlan.querySelector('select[name="dp_date"]').value = plan.date;

    showPlan.querySelector('input[name="p_title"]').value = plan.title;
    showPlan.querySelector('textarea[name="p_body"]').value = plan.body;

    let planImg = showPlan.querySelector("img.plan_img");

    if (plan.img_name) {
        planImg.src = `/planUploadImg/${plan.ori_owner_id}/${plan.img_name}`;
        planImg.style.display = 'block';
    } else {
        planImg.src = '';
        planImg.style.display = 'none';
    }

    showPlan.querySelector('input[value="MODIFY"]').dataset.no = plan.no;

    showPlan.querySelector('input[value="DELETE"]').dataset.no = plan.no;

    showPlan.dataset.ori_no = plan.ori_no;

    showPlan.style.display = "block";
}

// 상세/수정 모달 닫기
function hideDetailPlanView() {
    document.querySelector('#show_plan input[name="p_title"]').value = '';
    document.querySelector('#show_plan textarea[name="p_body"]').value = '';
    document.querySelector('#show_plan input[name="p_file"]').value = '';

    let planImg = document.querySelector('#show_plan img.plan_img');
    if (planImg) {
        planImg.src = '';
        planImg.style.display = 'none';
    }

    document.querySelector('#show_plan').style.display = 'none';
}

function openPlanDetailFromQueryString() {
    const params = new URLSearchParams(window.location.search);
    const planNo = params.get("planNo");

    if (planNo) {
        fetchGetPlan(planNo);
    }
}

