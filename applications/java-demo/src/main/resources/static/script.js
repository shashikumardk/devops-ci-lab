"use strict";
const value = document.querySelector("#value");
const expression = document.querySelector("#expression");
const error = document.querySelector("#error");
const statusIndicator = document.querySelector("#status");
const buttons = [...document.querySelectorAll("[data-key]")];
const symbols = {add:"+", subtract:"−", multiply:"×", divide:"÷"};
let current = "0", left = null, operation = null, replace = true, busy = false, caption = "Ready to calculate";

function render() {
    value.textContent = current;
    expression.textContent = operation ? left + " " + symbols[operation] : caption;
    for (const button of buttons) {
        button.disabled = busy;
        button.classList.toggle("selected", button.dataset.key === operation);
    }
    statusIndicator.innerHTML = busy ? "<i></i> WORKING" : "<i></i> READY";
}
function clearError() { error.hidden = true; error.textContent = ""; }
function showError(message) { error.textContent = message; error.hidden = false; }
function reset() { current = "0"; left = null; operation = null; replace = true; caption = "Ready to calculate"; }
function normalized(number) { return number.endsWith(".") ? number.slice(0,-1) : number; }

async function calculate() {
    if (!operation || replace) return false;
    const right = normalized(current);
    busy = true;
    clearError();
    render();
    try {
        const response = await fetch("/api/calculate", {
            method:"POST", headers:{"Content-Type":"application/json"},
            body:JSON.stringify({left:normalized(left), right, operation})
        });
        const data = await response.json();
        if (!response.ok) throw new Error(data.message || "Calculation failed.");
        if (typeof data.result !== "string") throw new Error("Unexpected server response.");
        caption = left + " " + symbols[operation] + " " + right + " =";
        current = data.result;
        left = null;
        operation = null;
        replace = true;
        return true;
    } catch (problem) {
        showError(problem.message || "Unable to contact the Java API.");
        return false;
    } finally {
        busy = false;
        render();
    }
}

async function press(key) {
    if (busy) return;
    clearError();
    if (key === "clear") { reset(); }
    else if (/^[0-9.]$/.test(key)) {
        if (replace) { current = "0"; replace = false; if (!operation) caption = "Ready to calculate"; }
        if (key === ".") { if (!current.includes(".") && current.length < 100) current += "."; }
        else if (current.length < 100) {
            current = current === "0" ? key : current === "-0" ? "-" + key : current + key;
        }
    } else if (key === "sign") {
        if (replace && operation) current = "0";
        current = current.startsWith("-") ? current.slice(1) : "-" + current;
        replace = false;
    } else if (key === "backspace") {
        if (!replace) { current = current.slice(0,-1); if (!current || current === "-") current = "0"; }
    } else if (Object.hasOwn(symbols,key)) {
        if (operation && !replace && !(await calculate())) return;
        left = normalized(current); operation = key; replace = true;
    } else if (key === "equals") { await calculate(); }
    render();
}
for (const button of buttons) button.addEventListener("click", () => press(button.dataset.key));
const keyboard = { "+":"add","-":"subtract","*":"multiply","/":"divide","Enter":"equals","=":"equals","Escape":"clear","Backspace":"backspace" };
document.addEventListener("keydown", event => {
    if (event.ctrlKey || event.metaKey || event.altKey) return;
    const key = /^[0-9.]$/.test(event.key) ? event.key : (Object.hasOwn(keyboard, event.key) ? keyboard[event.key] : null);
    if (!key) return;
    event.preventDefault();
    press(key);
});
render();
