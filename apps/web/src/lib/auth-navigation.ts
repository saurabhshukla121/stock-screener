export function signInPath(next: string) {
  return `/sign-in?${new URLSearchParams({ next })}`;
}

export function postSignInPath(requestedPath: string | null) {
  const origin = window.location.origin;
  if (!requestedPath || !/^\/app(?:\/|[?#]|$)/.test(requestedPath) || requestedPath.includes("\\")) {
    return "/app";
  }
  const target = new URL(requestedPath, origin);
  if (target.origin === origin && /^\/app(?:\/|$)/.test(target.pathname)) {
    return `${target.pathname}${target.search}${target.hash}`;
  }
  return "/app";
}
