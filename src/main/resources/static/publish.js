const publishForm = document.getElementById("publishForm");
const publishMessage = document.getElementById("publishMessage");
const publishTime = document.getElementById("publishTime");
const publishDeparture = document.getElementById("publishDeparture");
const publishArrival = document.getElementById("publishArrival");
const publishDepartureAddress = document.getElementById("publishDepartureAddress");
const publishArrivalAddress = document.getElementById("publishArrivalAddress");

let departureCityPoint = null;
let arrivalCityPoint = null;
let departurePoint = null;
let arrivalPoint = null;

const publishDistance = document.getElementById("publishDistance");
const publishDistanceText = document.getElementById("publishDistanceText");
let distanceRequestId = 0;

async function calculatePublishDistance() {
    const currentRequest = ++distanceRequestId;
    publishDistance.value = "";
    publishDistanceText.textContent = "Select both addresses";

    if (!departurePoint || !arrivalPoint) return;

    const params = new URLSearchParams({
        departureLat: departurePoint.lat,
        departureLon: departurePoint.lon,
        arrivalLat: arrivalPoint.lat,
        arrivalLon: arrivalPoint.lon
    });

    try {
        publishDistanceText.textContent = "Calculating distance...";

        const response = await fetch("/api/routes/distance?" + params);
        if (!response.ok) throw new Error("Route calculation failed");

        const distance = await response.json();

        if (currentRequest !== distanceRequestId) return;

        publishDistance.value = distance;
        publishDistanceText.textContent = Number(distance).toFixed(1) + " km";

    } catch (error) {
        if (currentRequest !== distanceRequestId) return;

        publishDistanceText.textContent = "Distance unavailable";
        publishMessage.textContent = "Could not calculate the route distance.";
        publishMessage.style.color = "#dc2626";
    }
}

function setupPublishAutocomplete(input, suggestionsId, minLength, getUrl, onSelect, onEdit) {
    const suggestions = document.getElementById(suggestionsId);
    let timer;
    let requestId = 0;

    input.addEventListener("input", () => {
        onEdit();
        clearTimeout(timer);
        const currentRequest = ++requestId;
        const text = input.value.trim();

        suggestions.replaceChildren();
        suggestions.hidden = true;

        if (text.length < minLength) return;

        timer = setTimeout(async () => {
            const url = getUrl(text);
            if (!url) return;

            try {
                const response = await fetch(url);
                if (!response.ok) throw new Error("Location search failed");

                const results = await response.json();
                if (currentRequest !== requestId) return;

                suggestions.replaceChildren();

                results.forEach(item => {
                    const option = document.createElement("button");
                    option.type = "button";
                    option.className = "address-option";
                    option.textContent = item.formatted || item.name;

                    option.addEventListener("click", () => {
                        input.value = item.formatted || item.name;
                        onSelect(item);
                        ++requestId;
                        suggestions.hidden = true;
                        suggestions.replaceChildren();
                    });

                    suggestions.appendChild(option);
                });

                if (results.length === 0) {
                    const info = document.createElement("div");
                    info.className = "address-option";
                    info.textContent = "No locations found";
                    suggestions.appendChild(info);
                }

                suggestions.hidden = false;
            } catch (error) {
                if (currentRequest === requestId) {
                    suggestions.hidden = true;
                    console.error(error);
                }
            }
        }, 350);
    });

    document.addEventListener("click", event => {
        if (event.target !== input && !suggestions.contains(event.target)) {
            suggestions.hidden = true;
        }
    });
}

setupPublishAutocomplete(
    publishDeparture, "publishDepartureSuggestions", 2,
    text => "/api/locations/cities?" + new URLSearchParams({text}),
    city => {
        departureCityPoint = city;
        departurePoint = null;
        publishDepartureAddress.value = "";
        calculatePublishDistance();
    },
    () => {
        departureCityPoint = null;
        departurePoint = null;
        publishDepartureAddress.value = "";
        calculatePublishDistance();
    }
);

setupPublishAutocomplete(
    publishArrival, "publishArrivalSuggestions", 2,
    text => "/api/locations/cities?" + new URLSearchParams({text}),
    city => {
        arrivalCityPoint = city;
        arrivalPoint = null;
        publishArrivalAddress.value = "";
    },
    () => {
        arrivalCityPoint = null;
        arrivalPoint = null;
        publishArrivalAddress.value = "";
    }
);

setupPublishAutocomplete(
    publishDepartureAddress, "publishDepartureAddressSuggestions", 3,
    text => departureCityPoint
        ? "/api/locations/search?" + new URLSearchParams({
        text,
        city: publishDeparture.value,
        cityLat: departureCityPoint.lat,
        cityLon: departureCityPoint.lon
    })
        : null,
    address => {
        departurePoint = address;
        calculatePublishDistance();
    },
    () => {
        departurePoint = null;
        calculatePublishDistance();
    }
);

setupPublishAutocomplete(
    publishArrivalAddress, "publishArrivalAddressSuggestions", 3,
    text => arrivalCityPoint
        ? "/api/locations/search?" + new URLSearchParams({
        text,
        city: publishArrival.value,
        cityLat: arrivalCityPoint.lat,
        cityLon: arrivalCityPoint.lon
    })
        : null,
    address => {
        arrivalPoint = address;
        calculatePublishDistance();
    },
    () => {
        arrivalPoint = null;
        calculatePublishDistance();
    }
);

async function getCsrfToken() {
    const response = await fetch("/api/auth/csrf");

    if (!response.ok) {
        throw new Error("Failed to get CSRF token");
    }

    return await response.text();
}

function updatePublishMinTime() {
    const now = new Date();
    const localTime = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
    publishTime.min = localTime.toISOString().slice(0, 16);
}

updatePublishMinTime();
publishTime.addEventListener("focus", updatePublishMinTime);

publishForm.addEventListener("submit", async function (event) {
    event.preventDefault();

    publishMessage.textContent = "";

    const distanceKm = Number(document.getElementById("publishDistance").value);

    if (!Number.isFinite(distanceKm) || distanceKm <= 0) {
        publishMessage.textContent = "Please wait for the distance calculation.";
        return;
    }

    const trip = {
        departureCity: publishDeparture.value,
        arrivalCity: publishArrival.value,
        departureLat: departurePoint?.lat,
        departureLon: departurePoint?.lon,
        arrivalLat: arrivalPoint?.lat,
        arrivalLon: arrivalPoint?.lon,
        departureTime: publishTime.value,
        totalSeats: Number(document.getElementById("publishSeats").value),
        fuelConsumption: Number(document.getElementById("publishConsumption").value),
        fuelPrice: Number(document.getElementById("publishFuelPrice").value)
    };

    if (trip.departureCity === trip.arrivalCity) {
        publishMessage.textContent = "Departure and arrival cities must be different";
        return;
    }

    if (!departureCityPoint || !arrivalCityPoint || !departurePoint || !arrivalPoint) {
        publishMessage.textContent = "Please select both cities and addresses from the suggestions.";
        publishMessage.style.color = "#dc2626";
        return;
    }

    try {
        const csrfToken = await getCsrfToken();

        const response = await fetch("/api/trips", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "X-CSRF-TOKEN": csrfToken
            },
            body: JSON.stringify(trip)
        });

        if (!response.ok) {
            throw new Error(await response.text());
        }

        const tripId = await response.text();

        publishMessage.textContent = "Trip published successfully! ID: " + tripId;
        publishMessage.style.color = "#16734F";

        publishForm.reset();

        distanceRequestId++;
        publishDistance.value = "";
        publishDistanceText.textContent = "Select both addresses";

        departureCityPoint = null;
        arrivalCityPoint = null;
        departurePoint = null;
        arrivalPoint = null;
        calculatePublishDistance();

    } catch (error) {
        publishMessage.textContent = "Failed to publish trip: " + error.message;
        publishMessage.style.color = "#dc2626";
    }
});

async function loadPublishUser() {
    try {
        const response = await fetch("/api/auth/me", {
            headers: {"Accept": "application/json"}
        });

        if (!response.ok || response.redirected) {
            return;
        }

        const user = await response.json();

        document.getElementById("username").textContent = user.name;
        document.getElementById("username").style.display = "inline";
        document.getElementById("logoutButton").style.display = "inline";

    } catch (error) {
        console.error("Failed to load user:", error);
    }
}

document.getElementById("logoutButton").addEventListener("click", async () => {
    try {
        const csrfToken = await getCsrfToken();

        const response = await fetch("/logout", {
            method: "POST",
            headers: {
                "X-CSRF-TOKEN": csrfToken
            }
        });

        if (!response.ok) {
            throw new Error("Logout failed");
        }

        window.location.href = "/login.html?logout";

    } catch (error) {
        console.error("Logout error:", error);
    }
});

loadPublishUser();
