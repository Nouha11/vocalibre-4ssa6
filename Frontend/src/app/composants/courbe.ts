// Relie des points [x, y] par une courbe douce (attribut "d" d'un <path> SVG).
// C'est la ligne de la voix, dessinee partout dans l'application.
export function tracer(points: number[][]): string {
  let d = `M${points[0][0]} ${points[0][1]}`;
  for (let i = 0; i < points.length - 1; i++) {
    const avant = points[i - 1] ?? points[i];
    const [x1, y1] = points[i];
    const [x2, y2] = points[i + 1];
    const apres = points[i + 2] ?? points[i + 1];
    d += ` C${x1 + (x2 - avant[0]) / 6} ${y1 + (y2 - avant[1]) / 6}`;
    d += ` ${x2 - (apres[0] - x1) / 6} ${y2 - (apres[1] - y1) / 6} ${x2} ${y2}`;
  }
  return d;
}
