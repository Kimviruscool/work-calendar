// ================================================
// bookings 는 calendar.html 에서 th:inline="javascript" 로
// 서버 DTO 목록을 그대로 JSON 변환해서 넘겨준 전역 변수다.
// 필드명은 BookingDTO 의 getter 기준 : bookingId, category, bookDate, timeSlot, title, content
// ================================================

var today = new Date();
today.setHours(0, 0, 0, 0);

var viewYear = today.getFullYear();     // 현재 보고 있는 달력의 연도
var viewMonth = today.getMonth();       // 현재 보고 있는 달력의 월 (0~11)
var selectedDate = new Date(today);     // 선택한 날짜 (기본: 오늘)
var editingBookingId = null;            // null 이면 신규 등록 모드, 값이 있으면 수정 모드

var MONTH_NAMES = ['January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'];
var WEEKDAY_NAMES = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

var bookForm = document.getElementById('bookForm');
var addAction = bookForm.getAttribute('action');
var updateAction = bookForm.getAttribute('data-update-action');

// Date -> "yyyy-MM-dd" 문자열
function toDateStr(d) {
    var m = String(d.getMonth() + 1).padStart(2, '0');
    var day = String(d.getDate()).padStart(2, '0');
    return d.getFullYear() + '-' + m + '-' + day;
}

// ================================================
// 시/분 드롭다운 : 00~23시, 00~59분만 선택 가능 (더 이상 스크롤/순환되지 않음)
// ================================================
function fillOptions(selectEl, count) {
    for (var i = 0; i < count; i++) {
        var v = String(i).padStart(2, '0');
        var opt = document.createElement('option');
        opt.value = v;
        opt.textContent = v;
        selectEl.appendChild(opt);
    }
}

function initTimeSelects() {
    fillOptions(document.getElementById('startHour'), 24);
    fillOptions(document.getElementById('startMinute'), 60);
    fillOptions(document.getElementById('endHour'), 24);
    fillOptions(document.getElementById('endMinute'), 60);
    console.log('[기능확인] 시/분 선택 목록 생성 완료 (00시~23시, 00분~59분)');
}

// "HH:MM" -> 시/분 드롭다운에 값 반영
function setTimeSelects(hourId, minuteId, hhmm) {
    var parts = (hhmm || '00:00').split(':');
    document.getElementById(hourId).value = parts[0] || '00';
    document.getElementById(minuteId).value = parts[1] || '00';
}

// 시/분 드롭다운 값을 합쳐서 "HH:MM" 문자열로
function getTimeFromSelects(hourId, minuteId) {
    return document.getElementById(hourId).value + ':' + document.getElementById(minuteId).value;
}

// 해당 날짜에 내 일정이 있는지 (bookDate 는 "yyyy-MM-dd" 문자열로 내려온다)
function bookingsOf(dateStr) {
    return bookings.filter(function (b) { return b.bookDate === dateStr; });
}

// ================================================
// 기능 1 : 좌측 미니 날짜 표시
// ================================================
function renderMiniDate() {
    var dayNum = String(selectedDate.getDate()).padStart(2, '0');
    document.getElementById('miniDay').textContent = dayNum;
    document.getElementById('miniWeekday').textContent = WEEKDAY_NAMES[selectedDate.getDay()];
    document.getElementById('miniDateText').textContent =
        dayNum + ' ' + MONTH_NAMES[selectedDate.getMonth()] + ' ' + selectedDate.getFullYear();

    renderMemoList();
    console.log('[기능확인] 좌측 날짜 갱신 : ' + toDateStr(selectedDate));
}

// ================================================
// 기능 2 : 좌측 메모지 스타일 스케줄 목록
// ================================================
function renderMemoList() {
    var box = document.getElementById('memoList');
    box.innerHTML = '';
    var list = bookingsOf(toDateStr(selectedDate));

    if (list.length === 0) {
        var empty = document.createElement('div');
        empty.className = 'memo-empty';
        empty.textContent = '등록된 일정이 없습니다.';
        box.appendChild(empty);
    }

    list.forEach(function (b) {
        var card = document.createElement('div');
        card.className = 'memo-card';
        if (b.bookingId === editingBookingId) {
            card.classList.add('editing');
        }

        var time = document.createElement('div');
        time.className = 'memo-time';
        time.textContent = b.timeSlot + ' · ' + b.category;

        var title = document.createElement('div');
        title.className = 'memo-title';
        title.textContent = b.title;

        var content = document.createElement('div');
        content.className = 'memo-content';
        content.textContent = b.content || '';

        var actions = document.createElement('div');
        actions.className = 'memo-actions';

        var editBtn = document.createElement('button');
        editBtn.type = 'button';
        editBtn.className = 'edit-btn';
        editBtn.textContent = '✎';
        editBtn.title = '일정 수정';
        editBtn.onclick = function () { editBooking(b.bookingId); };

        var delBtn = document.createElement('button');
        delBtn.type = 'button';
        delBtn.className = 'del-btn';
        delBtn.textContent = '✕';
        delBtn.title = '일정 삭제';
        delBtn.onclick = function () { deleteBooking(b.bookingId); };

        actions.appendChild(editBtn);
        actions.appendChild(delBtn);

        card.appendChild(time);
        card.appendChild(title);
        card.appendChild(content);
        card.appendChild(actions);
        box.appendChild(card);
    });
    console.log('[기능확인] 메모지 목록 표시 : ' + list.length + '건');
}

// ================================================
// 기능 3 : 캘린더 그리드 렌더링 (지난 날짜도 선택 가능)
// ================================================
function renderCalendar() {
    var grid = document.getElementById('calGrid');
    grid.innerHTML = '';

    // 월 라벨 (예: JULY 2026)
    document.getElementById('monthLabel').textContent =
        MONTH_NAMES[viewMonth].toUpperCase() + ' ' + viewYear;

    // 요일 헤더 : M T W T F S S (월요일 시작)
    var dows = ['M', 'T', 'W', 'T', 'F', 'S', 'S'];
    dows.forEach(function (d) {
        var cell = document.createElement('div');
        cell.className = 'dow';
        cell.textContent = d;
        grid.appendChild(cell);
    });

    var firstDay = new Date(viewYear, viewMonth, 1);
    var lastDate = new Date(viewYear, viewMonth + 1, 0).getDate();

    // 월요일 시작 기준 빈 칸 개수 (일요일=0 -> 6칸)
    var blanks = (firstDay.getDay() + 6) % 7;
    for (var i = 0; i < blanks; i++) {
        var empty = document.createElement('div');
        empty.className = 'day empty';
        grid.appendChild(empty);
    }

    for (var d = 1; d <= lastDate; d++) {
        (function (dayNum) {
            var cellDate = new Date(viewYear, viewMonth, dayNum);
            var cell = document.createElement('div');
            cell.className = 'day';
            cell.textContent = dayNum;

            var dateStr = toDateStr(cellDate);

            // 지난 날짜도 클릭해서 일정 추가/수정이 가능하다 (색만 옅게 표시)
            if (cellDate < today) {
                cell.classList.add('past');
            }
            cell.onclick = function () {
                selectedDate = cellDate;
                resetForm();
                console.log('[기능확인] 날짜 선택 : ' + dateStr);
                renderCalendar();
                renderMiniDate();
            };

            if (dateStr === toDateStr(selectedDate)) {
                cell.classList.add('selected');
            }
            if (bookingsOf(dateStr).length > 0) {
                cell.classList.add('has-booking');
            }

            grid.appendChild(cell);
        })(d);
    }
    console.log('[기능확인] 캘린더 렌더링 : ' + MONTH_NAMES[viewMonth] + ' ' + viewYear);
}

// ================================================
// 기능 4 : 월 이동 (← →)
// ================================================
document.getElementById('prevMonth').onclick = function () {
    viewMonth--;
    if (viewMonth < 0) { viewMonth = 11; viewYear--; }
    console.log('[기능확인] 이전 달 이동 : ' + (viewMonth + 1) + '월');
    renderCalendar();
};

document.getElementById('nextMonth').onclick = function () {
    viewMonth++;
    if (viewMonth > 11) { viewMonth = 0; viewYear++; }
    console.log('[기능확인] 다음 달 이동 : ' + (viewMonth + 1) + '월');
    renderCalendar();
};

// ================================================
// 기능 5 : 신규 등록 / 수정 폼 상태 전환
// ================================================
function resetForm() {
    editingBookingId = null;
    document.getElementById('formBookingId').value = '';
    document.getElementById('categorySelect').value = 'WORK';
    setTimeSelects('startHour', 'startMinute', '00:00');
    setTimeSelects('endHour', 'endMinute', '23:59');
    document.getElementById('titleInput').value = '';
    document.getElementById('contentInput').value = '';
    document.getElementById('cancelEditBtn').style.display = 'none';
    bookForm.action = addAction;
    renderMemoList();
    console.log('[기능확인] 신규 등록 모드로 전환');
}

function editBooking(bookingId) {
    var b = bookings.find(function (x) { return x.bookingId === bookingId; });
    if (!b) {
        return;
    }

    editingBookingId = bookingId;
    document.getElementById('formBookingId').value = bookingId;
    document.getElementById('categorySelect').value = b.category;

    var parts = b.timeSlot.split(' - ');
    setTimeSelects('startHour', 'startMinute', parts[0]);
    setTimeSelects('endHour', 'endMinute', parts[1]);
    document.getElementById('titleInput').value = b.title || '';
    document.getElementById('contentInput').value = b.content || '';
    document.getElementById('cancelEditBtn').style.display = 'inline';
    bookForm.action = updateAction;

    renderMemoList();
    console.log('[기능확인] 일정 수정 모드 진입 : bookingId=' + bookingId);
}

document.getElementById('cancelEditBtn').onclick = function (e) {
    e.preventDefault();
    resetForm();
};

// ================================================
// 기능 6 : SAVE (일정 등록 / 수정 전송)
// ================================================
bookForm.onsubmit = function (e) {
    var startTime = getTimeFromSelects('startHour', 'startMinute');
    var endTime = getTimeFromSelects('endHour', 'endMinute');
    var title = document.getElementById('titleInput').value.trim();

    if (endTime <= startTime) {
        e.preventDefault();
        document.getElementById('msgLine').textContent = '종료 시간은 시작 시간보다 늦어야 합니다.';
        console.log('[기능확인] SAVE 실패 : 종료시간 <= 시작시간');
        return false;
    }
    if (!title) {
        e.preventDefault();
        document.getElementById('msgLine').textContent = '제목을 입력해 주세요.';
        console.log('[기능확인] SAVE 실패 : 제목 미입력');
        return false;
    }

    var timeSlot = startTime + ' - ' + endTime;
    document.getElementById('formCategory').value = document.getElementById('categorySelect').value;
    document.getElementById('formDate').value = toDateStr(selectedDate);
    document.getElementById('formSlot').value = timeSlot;
    document.getElementById('formTitle').value = title;
    document.getElementById('formContent').value = document.getElementById('contentInput').value;

    console.log('[기능확인] SAVE 전송 (' + (editingBookingId ? '수정' : '신규') + ') : '
        + toDateStr(selectedDate) + ' / ' + timeSlot + ' / ' + title);
    return true;
};

// ================================================
// 기능 7 : 일정 삭제
// ================================================
function deleteBooking(bookingId) {
    if (!confirm('이 일정을 삭제할까요?')) {
        return;
    }
    document.getElementById('deleteBookingId').value = bookingId;
    console.log('[기능확인] 일정 삭제 전송 : bookingId=' + bookingId);
    document.getElementById('deleteForm').submit();
}

// ================================================
// 초기 렌더링
// ================================================
initTimeSelects();
setTimeSelects('startHour', 'startMinute', '00:00');
setTimeSelects('endHour', 'endMinute', '23:59');
renderCalendar();
renderMiniDate();
