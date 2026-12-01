let selectedOwnerId = null;
document.addEventListener("DOMContentLoaded", function () {

    console.log('DOCUMENT READY!!');

    if (document.querySelector('.admin_table')) {

        const pageType =
            document.body.dataset.page;

        if (pageType === 'admin-list') {
            fetchGetAdmins();
        }

        if (pageType === 'user-list') {
            fetchGetUsers();
        }

        initEvents();

    }

});

async function fetchGetAdmins(keyword = "") {
    console.log('fetchGetAdmins()');

    try {
        let response = await fetch(`/admin/admins?keyword=${encodeURIComponent(keyword)}`, {
            method: 'GET',
            headers: {
                'Content-Type': 'application/json; charset=utf-8'
            }
        });

        if (!response.ok) {
            throw new Error('Network response was not ok');
        }

        let data = await response.json();
        let admins = data.admins;

        let tbody = document.querySelector(".admin_table tbody");
        tbody.innerHTML = "";

        for (let i = 0; i < admins.length; i++) {
            let template = document.querySelector('#list-template').content.cloneNode(true);

            template.querySelector('tr').setAttribute('id', 'admin_' + admins[i].no);
            template.querySelector('.no').textContent = admins[i].no;
            template.querySelector('.id').textContent = admins[i].id;
            template.querySelector('.mail').textContent = admins[i].mail;
            template.querySelector('.phone').textContent = admins[i].phone;

            template.querySelector('.reg_date').textContent =
                admins[i].reg_date?.replace('T', ' ') ?? '';

            template.querySelector('.mod_date').textContent =
                admins[i].mod_date?.replace('T', ' ') ?? '';

            const authorityCell = template.querySelector('.authority');

            if (admins[i].role_name === 'SUPER_ADMIN') {
                authorityCell.innerHTML = `<span class="super_admin_badge">SUPER_ADMIN</span>`;
            } else {
                authorityCell.innerHTML = `
                    <select name="authority" admin_no="${admins[i].no}">
                        <option value="3">PRE_ADMIN</option>
                        <option value="2">ADMIN</option>
                    </select>
                `;

                authorityCell.querySelector('select').value = admins[i].authority_no;
            }

            tbody.appendChild(template);
        }

    } catch (error) {
        console.log('fetchGetAdmins() COMMUNICATION ERROR!!', error);
    }
}

function searchAdmins() {
    const keyword = document.getElementById("search_keyword").value;
    fetchGetAdmins(keyword);
}

async function fetchGetUsers() {

    console.log('fetchGetUsers()');

    try {

        let response = await fetch('/admin/users', {
            method: 'GET',
            headers: {
                'Content-Type': 'application/json; charset=utf-8'
            }
        });

        if (!response.ok) {
            throw new Error('Network response was not ok');
        }

        let data = await response.json();

        console.log('data: ', data);

        let users = data.users;

        let tbody =
            document.querySelector(".admin_table tbody");

        tbody.innerHTML = "";

        for (let i = 0; i < users.length; i++) {

            let template =
                document.querySelector('#list-template')
                    .content.cloneNode(true);

            template.querySelector('tr')
                .setAttribute('id', 'user_' + users[i].no);

            template.querySelector('.no').textContent =
                users[i].no;

            template.querySelector('.id').textContent =
                users[i].id;

            template.querySelector('.mail').textContent =
                users[i].mail;

            template.querySelector('.phone').textContent =
                users[i].phone;

            template.querySelector('.reg_date').textContent =
                users[i].reg_date?.replace('T', ' ') ?? '';

            template.querySelector('.mod_date').textContent =
                users[i].mod_date?.replace('T', ' ') ?? '';

            const authorityCell =
                template.querySelector('.authority');

            if (users[i].role_name === 'USER') {

                authorityCell.innerHTML =
                    `<span class="admin_badge">USER</span>`;

            } else {

                authorityCell.innerHTML = `
                    <select name="authority"
                            user_no="${users[i].no}">
                        <option value="5">PRE_USER</option>
                        <option value="4">USER</option>
                    </select>
                `;

                authorityCell.querySelector('select').value =
                    users[i].authority_no;

            }

            tbody.appendChild(template);

        }

    } catch (error) {

        console.log('fetchGetUsers() ERROR!!', error);

    }

}

function initEvents() {
    console.log('initEvents()');

    document.querySelector('.admin_table').addEventListener('change', function(event) {
        if (event.target.name === 'authority') {
            let adminNo = event.target.getAttribute('admin_no');
            let userNo = event.target.getAttribute('user_no');
            let authorityNo = event.target.value;

            if (adminNo) {
                fetchUpdateAdminAuthority(adminNo, authorityNo);
            }

            if (userNo) {
                fetchUpdateUserAuthority(userNo, authorityNo);
            }
        }
    });
}

const UPDATE_ADMIN_AUTHORITY_SUCCESS = 1;
const UPDATE_ADMIN_AUTHORITY_FAIL = 0;

async function fetchUpdateAdminAuthority(adminNo, authorityNo) {
    console.log('fetchUpdateAdminAuthority()');

    let reqData = JSON.stringify({
        authorityNo: Number(authorityNo)
    });

    try {
        let response = await fetch(`/admin/${adminNo}/auth`, {
            method: 'PUT',
            headers: {
                'Content-Type': 'application/json'
            },
            body: reqData
        });

        if (!response.ok) {
            throw new Error('Network response was not ok');
        }

        let data = await response.json();
        console.log('data: ', data);

        if (data.result === UPDATE_ADMIN_AUTHORITY_SUCCESS) {
            alert('권한이 변경되었습니다.');

            if (data.mod_date) {
                document.querySelector(`#admin_${adminNo} .mod_date`).textContent =
                    data.mod_date.replace('T', ' ');
            }

        } else {
            alert('권한 변경에 실패했습니다.');
        }

    } catch (error) {
        console.log('fetchUpdateAdminAuthority() COMMUNICATION ERROR!!', error);
        alert('권한 변경에 실패했습니다.');
    }
}

async function fetchUpdateUserAuthority(userNo, authorityNo) {
    let reqData = JSON.stringify({
        authorityNo: Number(authorityNo)
    });

    try {
        let response = await fetch(`/admin/users/${userNo}/auth`, {
            method: 'PUT',
            headers: {
                'Content-Type': 'application/json'
            },
            body: reqData
        });

        if (!response.ok) {
            throw new Error('Network response was not ok');
        }

        let data = await response.json();

        if (data.result === 1) {
            alert('사용자 권한이 변경되었습니다.');
        } else {
            alert('사용자 권한 변경에 실패했습니다.');
        }

    } catch (error) {
        console.log('fetchUpdateUserAuthority() ERROR!!', error);
        alert('사용자 권한 변경에 실패했습니다.');
    }
}

async function checkFile() {

    const fileName = document.getElementById("file_name").value;

    if (!fileName) {
        alert("파일명을 입력하세요.");
        return;
    }

    try {
        const response = await fetch("/admin/file_check", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded"
            },
            body: `fileName=${encodeURIComponent(fileName)}`
        });

        if (!response.ok) {
            throw new Error("파일 검사 실패");
        }

        const data = await response.json();

        const resultArea =
            document.getElementById("result_area");

        if (data.result) {

            resultArea.style.display = "block";
            resultArea.textContent = data.result;

        } else {

            resultArea.style.display = "none";

        }

        const previewImg = document.getElementById("preview_img");

        if (selectedOwnerId) {
            previewImg.src =
                `/planUploadImg/${selectedOwnerId}/${fileName}`;

            previewImg.style.display = "block";
        } else {
            previewImg.style.display = "none";
        }

    } catch (error) {
        console.log(error);
        alert("파일 검사 실패");
    }
}

document.addEventListener("DOMContentLoaded", function () {
    if (document.getElementById("upload_file_tbody")) {
        fetchUploadFiles();
    }
});

async function fetchUploadFiles() {
    try {
        const response = await fetch("/admin/upload_files");

        if (!response.ok) {
            throw new Error("파일 목록 조회 실패");
        }

        const data = await response.json();
        const files = data.files;

        const tbody = document.getElementById("upload_file_tbody");
        tbody.innerHTML = "";

        files.forEach(file => {
            tbody.innerHTML += `
                <tr>
                    <td>${file.no}</td>
                    <td>${file.ori_owner_id ?? file.owner_id}</td>
                    <td>${file.title}</td>
                    <td class="file_name_text">${file.img_name}</td>
                    <td>
                        <button type="button"
                                class="select_file_btn"
                                onclick="selectFileName('${file.img_name}', '${file.ori_owner_id ?? file.owner_id}')">
                            선택
                        </button>
                    </td>
                </tr>
            `;
        });

    } catch (error) {
        console.log(error);
    }
}

function selectFileName(fileName, ownerId) {
    document.getElementById("file_name").value = fileName;
    selectedOwnerId = ownerId;
}

