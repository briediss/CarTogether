const searchForm = document.getElementById('searchForm');
const tripResults = document.getElementById('tripResults');
const message = document.getElementById('message');
const resultsCount = document.getElementById('resultsCount');
const departureTimeInput = document.getElementById('departureTime');
const pickupLocation = document.getElementById("pickupLocation");
const dropoffLocation = document.getElementById("dropoffLocation");
const loginButton = document.getElementById("loginButton");
const username = document.getElementById("username");
const logoutButton = document.getElementById("logoutButton");
const departureCityInput = document.getElementById("departureCity");
const arrivalCityInput = document.getElementById("arrivalCity");

let pickupPoint = null;
let dropoffPoint = null;
let departureCityPoint = null;
let arrivalCityPoint = null;

const tomorrow = new Date();
tomorrow.setDate(tomorrow.getDate() + 1);
tomorrow.setHours(15, 10, 0, 0);

const year = tomorrow.getFullYear();
const month = String(tomorrow.getMonth() + 1).padStart(2, "0");
const day = String(tomorrow.getDate()).padStart(2, "0");

departureTimeInput.value = `${year}-${month}-${day}T15:10`;

searchForm.addEventListener('submit', function (event) {
    event.preventDefault();
    searchTrips();
});

function setupCityAutocomplete(input, suggestionsId, onSelect) {
    const suggestions = document.getElementById(suggestionsId);
    let timer;
    let requestId = 0;

    input.addEventListener("input", () => {
        onSelect(null);
        clearTimeout(timer);
        const currentRequest = ++requestId;
        const text = input.value.trim();

        suggestions.replaceChildren();
        suggestions.hidden = true;

        if (text.length < 2) return;

        timer = setTimeout(async () => {
            try {
                const params = new URLSearchParams({text: text});
                const response = await fetch("/api/locations/cities?" + params);

                if (!response.ok) throw new Error("City search failed");

                const cities = await response.json();

                if (currentRequest !== requestId) return;

                suggestions.replaceChildren();

                cities.forEach(city => {
                    const option = document.createElement("button");
                    option.type = "button";
                    option.className = "address-option";
                    option.textContent = city.name;

                    option.addEventListener("click", () => {
                        input.value = city.name;

                        onSelect({
                            lat: city.lat,
                            lon: city.lon
                        });

                        ++requestId;
                        suggestions.hidden = true;
                        suggestions.replaceChildren();
                    });

                    suggestions.appendChild(option);
                });

                if (cities.length === 0) {
                    const info = document.createElement("div");
                    info.className = "address-option";
                    info.textContent = "No cities found";
                    suggestions.appendChild(info);
                }

                suggestions.hidden = false;

            } catch (error) {
                if (currentRequest !== requestId) return;
                suggestions.hidden = true;
                console.error("City search failed:", error);
            }
        }, 350);
    });

    document.addEventListener("click", event => {
        if (event.target !== input && !suggestions.contains(event.target)) {
            suggestions.hidden = true;
        }
    });
}

setupCityAutocomplete(departureCityInput, "departureCitySuggestions", point => {
    departureCityPoint = point;
});

setupCityAutocomplete(arrivalCityInput, "arrivalCitySuggestions", point => {
    arrivalCityPoint = point;
});

function setupAddressAutocomplete(input, suggestionsId, cityInput, getCityPoint, onSelect) {
    const suggestions = document.getElementById(suggestionsId);
    let timer;
    let requestId = 0;

    input.addEventListener("input", () => {
        onSelect(null);
        clearTimeout(timer);

        const currentRequest = ++requestId;
        const text = input.value.trim();

        if (!getCityPoint()) {
            showMessage("Please select a city from the suggestions first.", false);
            return;
        }

        suggestions.replaceChildren();
        suggestions.hidden = true;

        if (text.length < 3) return;

        timer = setTimeout(async () => {
            const params = new URLSearchParams({
                text: text,
                city: cityInput.value.trim()
            });

            const cityPoint = getCityPoint();

            if (cityPoint) {
                params.set("cityLat", cityPoint.lat);
                params.set("cityLon", cityPoint.lon);
            }

            try {
                const response = await fetch("/api/locations/search?" + params);
                if (!response.ok) throw new Error("Address search failed");

                const addresses = await response.json();

                if (currentRequest !== requestId) return;

                suggestions.replaceChildren();

                addresses.forEach(address => {
                    const option = document.createElement("button");
                    option.type = "button";
                    option.className = "address-option";
                    option.textContent = address.formatted;

                    option.addEventListener("click", () => {
                        input.value = address.formatted;
                        onSelect({lat: address.lat, lon: address.lon});
                        ++requestId;
                        suggestions.hidden = true;
                        suggestions.replaceChildren();
                    });

                    suggestions.appendChild(option);
                });

                if (addresses.length === 0) {
                    const info = document.createElement("div");
                    info.textContent = "No addresses found";
                    info.className = "address-option";
                    suggestions.appendChild(info);
                }

                suggestions.hidden = false;
            } catch (error) {
                if (currentRequest !== requestId) return;
                suggestions.replaceChildren();
                suggestions.hidden = true;
                showMessage("Could not load addresses", false);
            }
        }, 350);
    });

    cityInput.addEventListener("input", () => {
        onSelect(null);
        input.value = "";
        clearTimeout(timer);
        ++requestId;
        suggestions.replaceChildren();
        suggestions.hidden = true;
    });

    document.addEventListener("click", event => {
        if (event.target !== input && !suggestions.contains(event.target)) {
            suggestions.hidden = true;
        }
    });
}

setupAddressAutocomplete(pickupLocation, "pickupSuggestions", departureCityInput, () => departureCityPoint, point => {
    pickupPoint = point;
});

setupAddressAutocomplete(dropoffLocation, "dropoffSuggestions", arrivalCityInput, () => arrivalCityPoint, point => {
    dropoffPoint = point;
});

function showMessage(text, success) {

    message.textContent = text;
    message.className = success ? "message-success" : "message-error";
}

async function searchTrips() {

    message.textContent = "";
    message.className = "";
    tripResults.innerHTML = "";

    const departureCity = document.getElementById("departureCity").value;
    const arrivalCity = document.getElementById("arrivalCity").value;
    const departureTime = departureTimeInput.value;

    const params = new URLSearchParams({
        departureCity: departureCity,
        arrivalCity: arrivalCity,
        departureTime: departureTime,
    });

    if (!pickupPoint || !dropoffPoint) {
        resultsCount.textContent = "0 found";
        showMessage("Please select both addresses from the suggestions.", false);
        return;
    }

    params.set("pickupLat", pickupPoint.lat);
    params.set("pickupLon", pickupPoint.lon);
    params.set("dropoffLat", dropoffPoint.lat);
    params.set("dropoffLon", dropoffPoint.lon);

    try {
        const response = await fetch("/api/trips/search?" + params);

        if (!response.ok) {
            throw new Error(await response.text());
        }

        const trips = await response.json();
        displayTrips(trips);

    } catch (error) {
        resultsCount.textContent = "0 found";
        showMessage(error.message, false);
    }
}

function displayTrips(trips) {
    tripResults.innerHTML = "";
    resultsCount.textContent = trips.length + " found";

    if (trips.length === 0) {
        tripResults.innerHTML =
            '<p class="empty-message">No rides found for your search.</p>';
        return;
    }

    trips.forEach(function (trip) {
        const card = document.createElement("div");
        card.className = "trip-card";

        const driver = document.createElement("div");
        driver.className = "driver-info";

        const avatar = document.createElement("div");
        avatar.className = "avatar";
        avatar.textContent = "👤";

        const driverText = document.createElement("div");

        const name = document.createElement("h3");
        name.textContent = trip.driverName;

        const rating = document.createElement("div");
        rating.className = "rating";
        rating.textContent = "⭐ " + trip.driverRating;

        driverText.append(name, rating);
        driver.append(avatar, driverText);

        const route = document.createElement("div");
        route.className = "trip-details";

        const from = document.createElement("p");
        from.textContent = "📍 " + trip.departureCity;

        const to = document.createElement("p");
        to.textContent = "📍 " + trip.arrivalCity;

        route.append(from, to);

        const dateInfo = document.createElement("div");
        dateInfo.className = "trip-details";

        const date = document.createElement("p");
        date.textContent = "📅 " + trip.departureTime.substring(0, 10);

        const time = document.createElement("p");
        time.textContent = "🕒 " + trip.departureTime.substring(11, 16);

        dateInfo.append(date, time);

        const seatsInfo = document.createElement("div");
        seatsInfo.className = "trip-details";

        const seats = document.createElement("p");
        seats.textContent = "👥 " + trip.availableSeats + " seats available";

        const detour = document.createElement("small");
        detour.textContent = "Detour: " + trip.detourMinutes + " min";

        seatsInfo.append(seats, detour);

        const actions = document.createElement("div");
        actions.className = "trip-actions";

        const price = document.createElement("div");
        price.className = "trip-price";
        price.textContent = trip.pricePerPerson.toFixed(2) + " €";

        const reserveButton = document.createElement("button");
        reserveButton.textContent = "Reserve";

        reserveButton.addEventListener("click", function () {
            bookTrip(trip.id, reserveButton);
        });

        actions.append(price, reserveButton);
        card.append(driver, route, dateInfo, seatsInfo, actions);
        tripResults.appendChild(card);
    });
}

async function getCsrfToken() {
    const response = await fetch("/api/auth/csrf");

    if (!response.ok) {
        throw new Error("Failed to get CSRF token");
    }

    return await response.text();
}

async function bookTrip(tripId, button) {
    button.disabled = true;
    message.textContent = "";

    try {
        const csrfToken = await getCsrfToken();
        const response = await fetch("/api/bookings?tripId=" + tripId, {
            method: "POST",
            headers: {
                "X-CSRF-TOKEN": csrfToken
            }
        });

        if (!response.ok) {
            throw new Error(await response.text());
        }

        await searchTrips();
        showMessage("Seat reserved successfully!", true);

    } catch (error) {
        showMessage(error.message, false);
    } finally {
        button.disabled = false;
    }
}

async function loadCurrentUser() {

    try {
        const response = await fetch("/api/auth/me", {
            headers: {"Accept": "application/json"}
        });

        if (!response.ok || response.redirected) {
            return;
        }

        const user = await response.json();

        username.textContent = user.name;
        username.style.display = "inline";
        loginButton.style.display = "none";
        logoutButton.style.display = "inline";

    } catch (error) {
        console.error("Failed to load user:", error);
    }
}

logoutButton.addEventListener("click", async () => {
    try {
        const csrfResponse = await fetch("/api/auth/csrf");
        if (!csrfResponse.ok) {
            throw new Error("Failed to get CSRF token");
        }

        const csrfToken = await csrfResponse.text();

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

loadCurrentUser();