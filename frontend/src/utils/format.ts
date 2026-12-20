export function formatUsd(amount: number, showDecimals = false): string {
  const hasCents = Math.abs(amount - Math.round(amount)) >= 0.005;
  return new Intl.NumberFormat("en-US", {
    style: "currency",
    currency: "USD",
    minimumFractionDigits: showDecimals || (amount < 100 && hasCents) ? 2 : 0,
    maximumFractionDigits: showDecimals || (amount < 100 && hasCents) ? 2 : 0
  }).format(amount);
}

export function formatInt(num: number): string {
  return new Intl.NumberFormat("en-US").format(Math.round(num));
}
