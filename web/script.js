function showSuccessToast(message, title = "Success!") {
    document.getElementById("successTitle").textContent = title;
    document.getElementById("successMessage").textContent = message;

    const toast = document.getElementById("successToast");
    toast.classList.add("show");
}

function closeSuccessToast() {
    document.getElementById("successToast").classList.remove("show");
}
document.addEventListener("DOMContentLoaded", function () {

    

    // SEARCH FUNCTIONALITY

    const searchInput = document.getElementById("itemSearch");
    const categorySelect = document.getElementById("categoryFilter");
    const searchButton = document.getElementById("searchButton");
    const itemGrid = document.querySelector(".item-grid");

    function searchItems() {
        const itemCards = itemGrid.querySelectorAll(".item-card");
        const keyword = searchInput.value.trim().toLowerCase();
        const category = categorySelect.value.toLowerCase();

        let visibleCount = 0;

        itemCards.forEach(card => {
            const name = card.querySelector("h3").textContent.toLowerCase();
            const itemCategory = card.querySelector(".item-category").textContent.trim().toLowerCase();

            const matchesName = name.includes(keyword);
            const matchesCategory =
                category === "all" || itemCategory === category;

            const matches = matchesName && matchesCategory;

            card.style.setProperty(
    "display",
    matches ? "flex" : "none",
    "important"
);

            if (matches) visibleCount++;
        });

        let noResults = document.querySelector(".no-results");

        if (!noResults) {
            noResults = document.createElement("p");
            noResults.className = "no-results";
            noResults.textContent = "No matching items found. Try another search.";
            document.querySelector(".item-grid").after(noResults);
        }

        noResults.style.display = visibleCount === 0 ? "block" : "none";
    }

    searchInput.addEventListener("input", searchItems);
    categorySelect.addEventListener("change", searchItems);
    searchButton.addEventListener("click", searchItems);

    searchInput.addEventListener("keydown", function(event) {
        if (event.key === "Enter") searchItems();
    });



    // DETAILS POPUP

    const modal = document.getElementById("detailsModal");
    const closeModal = document.getElementById("closeModal");
    const doneButton = document.getElementById("doneButton");
    const markReturnedButton = document.getElementById("markReturnedButton");
let currentItemId = null;

    function openDetails(card) {
        currentItemId = card.dataset.itemId;
        const image = card.querySelector(".item-image img");
        const status = card.querySelector(".item-image label");

        document.getElementById("modalImage").src = image.src;
        document.getElementById("modalImage").alt = image.alt;
        document.getElementById("modalStatus").textContent = status.textContent;
        document.getElementById("modalCategory").textContent =
            card.querySelector(".item-category").textContent;
        document.getElementById("modalTitle").textContent =
            card.querySelector("h3").textContent;
        document.getElementById("modalLocation").textContent =
            card.querySelector(".item-location").textContent;

        const itemName = card.querySelector("h3").textContent;

document.getElementById("modalDescription").textContent =
    card.dataset.description || "No additional description provided.";

        document.getElementById("modalStatus").style.background =
            status.textContent.trim().toUpperCase() === "LOST"
                ? "#e92e59"
                : "#20a65a";

        modal.classList.add("active");
    }

    itemGrid.addEventListener("click", function(event) {
        const link = event.target.closest(".item-bottom a");

        if (!link) return;

        event.preventDefault();
        openDetails(link.closest(".item-card"));
    });

    function hideModal() {
        modal.classList.remove("active");
    }

    closeModal.addEventListener("click", hideModal);
    doneButton.addEventListener("click", hideModal);
    markReturnedButton.addEventListener("click", async function() {

    if (!currentItemId) return;

    try {
        const response = await fetch("/api/return", {
            method: "POST",
            body: currentItemId
        });

        const result = await response.json();

        if (!response.ok || !result.success) {
            throw new Error(result.message || "Could not update item.");
        }

        hideModal();
        await loadRecentItems();

        showSuccessToast("Both reports have been marked as returned!", "Items Returned!");

    } catch (error) {
        alert(error.message);
    }
});

    modal.addEventListener("click", function(event) {
        if (event.target === modal) hideModal();
    });

    document.addEventListener("keydown", function(event) {
        if (event.key === "Escape") hideModal();
    });


// REPORT FORM POPUP

const reportModal = document.getElementById("reportModal");
const reportLostBtn = document.getElementById("reportLostBtn");
const reportFoundBtn = document.getElementById("reportFoundBtn");
const reportCloseBtn = document.getElementById("closeReport");
const reportType = document.getElementById("itemType");
const formTitle = document.getElementById("formTitle");

function openReportForm(type) {
    reportModal.classList.add("active");
    reportType.value = type;

    formTitle.textContent =
        type === "LOST" ? "Report a Lost Item" : "Report a Found Item";
}

reportLostBtn.addEventListener("click", function() {
    openReportForm("LOST");
});

reportFoundBtn.addEventListener("click", function() {
    openReportForm("FOUND");
});

function closeReportForm() {
    reportModal.classList.remove("active");
}

reportCloseBtn.addEventListener("click", closeReportForm);

reportModal.addEventListener("click", function(event) {
    if (event.target === reportModal) {
        closeReportForm();
    }
});



    // REPORT FORM SUBMISSION

    const itemReportForm = document.getElementById("itemReportForm");

    const itemDate = document.getElementById("itemDate");
    const today = new Date().toISOString().split("T")[0];

    itemDate.max = today;
    itemDate.value = today;


    // SUCCESS POPUP

    const successModal = document.getElementById("successModal");
    const successDone = document.getElementById("successDone");

    function showSuccessMessage() {
        successModal.classList.add("active");
    }

    successDone.addEventListener("click", function() {
        successModal.classList.remove("active");
    });

    successModal.addEventListener("click", function(event) {
        if (event.target === successModal) {
            successModal.classList.remove("active");
        }
    });



    // SEND REPORT TO JAVA BACKEND

itemReportForm.addEventListener("submit", async function(event) {
    event.preventDefault();

    const submitButton = itemReportForm.querySelector(".submit-report");
    submitButton.disabled = true;
    submitButton.textContent = "Submitting...";

    try {
        const data = new FormData();

        data.append("reporterName", document.getElementById("reporterName").value);
        data.append("reporterEmail", document.getElementById("reporterEmail").value);
        data.append("reporterPhone", document.getElementById("reporterPhone").value);
        data.append("itemName", document.getElementById("itemName").value);
        data.append("itemType", document.getElementById("itemType").value);
        data.append("itemCategory", document.getElementById("itemCategory").value);
        data.append("itemLocation", document.getElementById("itemLocation").value);
        data.append("itemDate", document.getElementById("itemDate").value);
        data.append("itemDescription", document.getElementById("itemDescription").value);

        const photo = document.getElementById("itemPhoto").files[0];

        if (photo) {
            data.append("itemPhoto", photo);
        }

        const response = await fetch("/api/report", {
            method: "POST",
            body: data
        });

        const result = await response.json();

        if (!response.ok || !result.success) {
            throw new Error(result.message || "Report submission failed.");
        }

        closeReportForm();
        itemReportForm.reset();
        itemDate.value = today;
        showSuccessToast(
    result.message,
    result.message.includes("matching item") ? "Possible Match Found!" : "Report Submitted!"
);

    } catch (error) {
        alert(error.message || "Unable to connect to the server.");
    } finally {
        submitButton.disabled = false;
        submitButton.textContent = "Submit Report →";
    }
});

    
    // LOAD ITEMS FROM MYSQL

    async function loadRecentItems() {
        try {
            const response = await fetch("/api/items");
            const result = await response.json();

            if (!response.ok || !result.success) {
                throw new Error("Could not load items");
            }

            itemGrid.innerHTML = "";

            result.items.forEach(item => {

                const card = document.createElement("div");
                card.dataset.itemId = item.id;
                card.className = "item-card";

                const status = item.type.toUpperCase();
                const labelClass =
                    status === "LOST" ? "lost-label" : "found-label";

               let imageUrl;

const itemName = item.name.toLowerCase();
const category = item.category.toLowerCase();

if (item.image) {
    imageUrl = "/" + item.image;

} else if (itemName.includes("earbud") || itemName.includes("headphone")) {
    imageUrl = "https://images.unsplash.com/photo-1606220945770-b5b6c2c55bf1?w=500";

} else if (itemName.includes("watch")) {
    imageUrl = "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=500";

} else if (category.includes("electronics") || category.includes("gadgets")) {
    imageUrl = "https://images.unsplash.com/photo-1498049794561-7780e7231661?w=500";

} else if (category.includes("books")) {
    imageUrl = "https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=500";

} else if (category.includes("accessories")) {
    imageUrl = "https://images.unsplash.com/photo-1511499767150-a48a237f0083?w=500";

} else {
    imageUrl = "https://images.unsplash.com/photo-1494438639946-1ebd1d20bf85?w=500";
}

                const reportDate = new Date(item.date + "T00:00:00");
                const today = new Date();
                const daysAgo = Math.floor(
                    (new Date(today.getFullYear(), today.getMonth(), today.getDate()) -
                    reportDate) / (1000 * 60 * 60 * 24)
                );

                let timeText;

                if (daysAgo === 0) {
                    timeText = "Today";
                } else if (daysAgo === 1) {
                    timeText = "Yesterday";
                } else {
                    timeText = daysAgo + " days ago";
                }

                card.innerHTML = `
                    <div class="item-image">
                        <img src="${imageUrl}" alt="${item.name}">
                        <label class="${labelClass}">${status}</label>
                    </div>

                    <div class="item-info">
                        <span class="item-category">${item.category}</span>
                        <h3>${item.name}</h3>
                        <p class="item-location">⌖ ${item.location}</p>

                        <div class="item-bottom">
                            <span>◷ ${timeText}</span>
                            <a href="#">View Details →</a>
                        </div>
                    </div>
                `;

                itemGrid.appendChild(card);

                card.dataset.description = item.description || "";
            });

            if (result.items.length === 0) {
                itemGrid.innerHTML =
                    "<p>No items have been reported yet.</p>";
            }

            searchItems();

        } catch (error) {
            console.error("Error loading items:", error);
            itemGrid.innerHTML =
                "<p>Unable to load items. Please try again.</p>";
        }
    }

    loadRecentItems();


});
