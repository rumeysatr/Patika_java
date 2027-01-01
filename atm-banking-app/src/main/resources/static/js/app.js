/* PatikaBank UI interactions — jQuery + Bootstrap helpers */
(function ($) {
    "use strict";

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

        // Quick amount chips
        $(".quick-amount").on("click", function () {
            var value = $(this).data("amount");
            var $amount = $("#amount");
            $amount.val(value).trigger("change").trigger("input").trigger("focus");
        });

        // Auto-submit filter selects
        $(".auto-submit-select").on("change", function () {
            $(this).closest("form").trigger("submit");
        });

        // Confirmation for sensitive actions (unlock account, etc.)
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

        // Auto dismiss positive notifications
        window.setTimeout(function () {
            $(".app-alert.alert-success, .app-alert.alert-info").fadeOut(400, function () {
                $(this).remove();
            });
        }, 6500);
    });
})(jQuery);
