// =========================
// 회원가입 유효성 검사
// =========================
function signupForm() {

    let form = document.signup_form;

    let id = form.id.value.trim();
    let pw = form.pw.value.trim();

    let mailId = form.mailId.value.trim();
    let mailDomain = form.mailDomain.value;
    let mailDomainDirect = form.mailDomainDirect.value.trim();

    let phone = form.phone.value.trim();

    // 아이디
    if (id === '') {
        showToast('아이디를 입력하세요.', 'error');
        form.id.focus();
        return;
    }

    // 비밀번호
    if (pw === '') {
        showToast('비밀번호를 입력하세요.', 'error');
        form.pw.focus();
        return;
    }

    // 이메일 아이디
    if (mailId === '') {
        showToast('이메일을 입력하세요.', 'error');
        form.mailId.focus();
        return;
    }

    // 이메일 도메인
    if (mailDomain === 'direct') {

        if (mailDomainDirect === '') {
            showToast('이메일 도메인을 입력하세요.', 'error');
            form.mailDomainDirect.focus();
            return;
        }

        mailDomain = mailDomainDirect;
    }

    // 최종 메일 조합
    form.mail.value = mailId + '@' + mailDomain;

    // 전화번호
    if (phone === '') {
        showToast('전화번호를 입력하세요.', 'error');
        form.phone.focus();
        return;
    }

    // 전화번호 형식 검사
    if (!/^010-\d{4}-\d{4}$/.test(phone)) {
        showToast('전화번호 형식이 올바르지 않습니다.', 'error');
        form.phone.focus();
        return;
    }

    form.submit();

}


// =========================
// 이메일 도메인 선택
// =========================
function handleDomainChange() {

    const domainSelect = document.getElementById('mailDomain');
    const directInput = document.getElementById('mailDomainDirect');

    if (domainSelect.value === 'direct') {

        directInput.disabled = false;
        directInput.focus();

    } else {

        directInput.disabled = true;
        directInput.value = '';

    }

}


// =========================
// 전화번호 자동 하이픈
// =========================
function formatPhone(input) {

    let value = input.value.replace(/[^0-9]/g, '');

    if (value.length < 4) {

        input.value = value;

    } else if (value.length < 8) {

        input.value =
            value.slice(0, 3) + '-' +
            value.slice(3);

    } else {

        input.value =
            value.slice(0, 3) + '-' +
            value.slice(3, 7) + '-' +
            value.slice(7, 11);

    }

}


// =========================
// 로그인 유효성 검사
// =========================
function signinForm() {

    let form = document.signin_form;

    if (form.id.value.trim() === '') {
        showToast('아이디를 입력하세요.', 'error');
        form.id.focus();
        return;
    }

    if (form.pw.value.trim() === '') {
        showToast('비밀번호를 입력하세요.', 'error');
        form.pw.focus();
        return;
    }

    const formData = new FormData(form);

    fetch('/member/signin_confirm', {
        method: 'POST',
        body: formData
    })
        .then(response => {
            if (!response.ok) {
                throw new Error('login failed');
            }
            return response.json();
        })
        .then(data => {

            console.log('login response:', data);

            if (data.role === 'ROLE_ADMIN' || data.role === 'ROLE_SUPER_ADMIN') {
                location.href = '/admin/list';
            } else {
                location.href = '/';
            }

        })
        .catch(error => {
            console.error(error);
            showToast('아이디 또는 비밀번호가 올바르지 않습니다.', 'error');
        });

}


// =========================
// 회원정보 수정 유효성 검사
// =========================
function modifyForm() {

    let form = document.modify_form;

    if (form.pw.value.trim() === '') {

        showToast('비밀번호를 입력하세요.', 'error');
        form.pw.focus();
        return;

    }

    if (form.mail.value.trim() === '') {

        showToast('이메일을 입력하세요.', 'error');
        form.mail.focus();
        return;

    }

    if (form.phone.value.trim() === '') {

        showToast('전화번호를 입력하세요.', 'error');
        form.phone.focus();
        return;

    }

    if (!/^010-\d{4}-\d{4}$/.test(form.phone.value.trim())) {

        showToast('전화번호 형식이 올바르지 않습니다.', 'error');
        form.phone.focus();
        return;

    }

    form.submit();

}


// =========================
// 비밀번호 찾기 유효성 검사
// =========================
function findpasswordForm() {

    let form = document.findpassword_form;

    if (form.id.value.trim() === '') {

        showToast('아이디를 입력하세요.', 'error');
        form.id.focus();
        return;

    }

    if (form.mail.value.trim() === '') {

        showToast('이메일을 입력하세요.', 'error');
        form.mail.focus();
        return;

    }

    form.submit();

}