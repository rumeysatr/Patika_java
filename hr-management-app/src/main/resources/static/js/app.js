/* PatikaHR UI interactions — jQuery + Bootstrap helpers */
(function ($) {
    "use strict";

    function parseDate(value) {
        if (!value) {
            return null;
        }
        var parts = value.split("-");
        if (parts.length !== 3) {
            return null;
        }
        return new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    }

    function countWorkingDays(startValue, endValue) {
        var start = parseDate(startValue);
        var end = parseDate(endValue);
        if (!start || !end || end < start) {
            return null;
        }
        var count = 0;
        var cursor = new Date(start.getTime());
        while (cursor <= end) {
            var day = cursor.getDay();
            if (day !== 0 && day !== 6) {
                count++;
            }
            cursor.setDate(cursor.getDate() + 1);
        }
        return count;
    }

    $(function () {
        // Mobile sidebar
        var $sidebar = $("#appSidebar");
        var $backdrop = $("#sidebarBackdrop");

        function closeSidebar() {
            $sidebar.removeClass("open");
            $backdrop.removeClass("show");
        }

        $("#sidebarToggle").on("click", function () {
            $sidebar.toggleClass("open");
            $backdrop.toggleClass("show");
        });

        $backdrop.on("click", closeSidebar);
        $(document).on("keydown", function (event) {
            if (event.key === "Escape") {
                closeSidebar();
            }
        });

        // Show / hide password
        $(".password-toggle").on("click", function () {
            var $button = $(this);
            var $input = $($button.data("target"));
            var isPassword = $input.attr("type") === "password";
            $input.attr("type", isPassword ? "text" : "password");
            $button.find("i")
                .toggleClass("bi-eye", !isPassword)
                .toggleClass("bi-eye-slash", isPassword);
            $button.attr("aria-label", isPassword ? "Şifreyi gizle" : "Şifreyi göster");
        });

        // Demo credential buttons on the login page
        $(".demo-cred").on("click", function () {
            var $button = $(this);
            $("#username").val($button.data("demo-username"));
            $("#password").val($button.data("demo-password")).trigger("focus");
        });

        // Auto-submit filter selects
        $(".auto-submit-select").on("change", function () {
            $(this).closest("form").trigger("submit");
        });

        // Confirmation for sensitive actions
        $("form[data-confirm]").on("submit", function (event) {
            var message = $(this).data("confirm");
            if (!window.confirm(message)) {
                event.preventDefault();
                event.stopImmediatePropagation();
            }
        });

        // Prevent double submits and show a busy state
        $("form[data-submit-once]").on("submit", function () {
            var $form = $(this);
            if ($form.data("submitting")) {
                return false;
            }
            $form.data("submitting", true);
            var $button = $form.find("button[type=submit]").first();
            $button.prop("disabled", true)
                .prepend('<span class="spinner-border spinner-border-sm me-1" role="status" aria-hidden="true"></span>');
        });

        // Live working day preview on the leave form
        function updateLeavePreview() {
            var $preview = $("#leaveDaysPreview");
            if (!$preview.length) {
                return;
            }
            var days = countWorkingDays($("#startDate").val(), $("#endDate").val());
            $preview.find("strong").text(days === null ? "—" : days + " iş günü");
        }

        $("#startDate, #endDate").on("change input", updateLeavePreview);
        updateLeavePreview();

        // Auto dismiss positive notifications
        window.setTimeout(function () {
            $(".app-alert.alert-success, .app-alert.alert-info").fadeOut(400, function () {
                $(this).remove();
            });
        }, 6500);
    });
})(jQuery);
