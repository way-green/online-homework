/**
 * 码上作业（CodeHive）测试数据生成脚本
 * 运行：node sql/generate_seed.js  → 生成同目录 data.sql
 * 设计目标：多专业、多班级、多课程、多角色，覆盖 草稿/待批改/已批改/迟交/未交/申诉 等全量业务状态。
 */
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

// ---------- 密码哈希（与后端 PasswordUtil 保持一致：PBKDF2-HMAC-SHA256, 120000 次） ----------
const SALT_HEX = '636f6465686976653230323664656d6f'; // "codehive2026demo" 的 hex，固定盐仅用于演示数据
const ITER = 120000;
const HASH_HEX = crypto.pbkdf2Sync('123456', Buffer.from(SALT_HEX, 'hex'), ITER, 32, 'sha256').toString('hex');
const PWD = `pbkdf2$${ITER}$${SALT_HEX}$${HASH_HEX}`;

// ---------- 工具 ----------
function q(v) {
  if (v === null || v === undefined) return 'NULL';
  return "'" + String(v).replace(/\\/g, '\\\\').replace(/'/g, "''") + "'";
}
function f1(v) { return Number(v).toFixed(1); }
function pad(n) { return n < 10 ? '0' + n : '' + n; }
function fmt(d) {
  return `${d.getUTCFullYear()}-${pad(d.getUTCMonth() + 1)}-${pad(d.getUTCDate())} ${pad(d.getUTCHours())}:${pad(d.getUTCMinutes())}:${pad(d.getUTCSeconds())}`;
}
function D(s) { const [date, time] = s.split(' '); const [y, m, d] = date.split('-').map(Number); const [hh, mm, ss] = time.split(':').map(Number); return new Date(Date.UTC(y, m - 1, d, hh, mm, ss || 0)); }
function mulberry32(seed) {
  let a = seed >>> 0;
  return function () {
    a |= 0; a = (a + 0x6D2B79F5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}
const rng = mulberry32(20261222);
const randInt = (min, max) => Math.floor(rng() * (max - min + 1)) + min;
const round1 = (v) => Math.round(v * 10) / 10;
const NOW = D('2026-12-22 11:30:00');
// 把作答/批改时间规整到 08:00–22:59 的“清醒时段”，避免种子数据出现凌晨三点交作业
function daytime(d) {
  const h = d.getUTCHours();
  if (h >= 8 && h < 23) return d;
  const r = new Date(d.getTime());
  const m = (h * 60 + d.getUTCMinutes()) % (15 * 60);
  r.setUTCHours(8 + Math.floor(m / 60), m % 60, d.getUTCSeconds(), 0);
  return r;
}

// ---------- 基础数据 ----------
const majors = [
  { id: 1, code: '080901', name: '计算机科学与技术', college: '信息工程学院' },
  { id: 2, code: '080902', name: '软件工程', college: '信息工程学院' },
  { id: 3, code: '080910', name: '数据科学与大数据技术', college: '信息工程学院' },
];

const classes = [
  { id: 1, code: 'CS2301', name: '计科2301', grade: 2023, majorId: 1 },
  { id: 2, code: 'CS2302', name: '计科2302', grade: 2023, majorId: 1 },
  { id: 3, code: 'SE2301', name: '软工2301', grade: 2023, majorId: 2 },
  { id: 4, code: 'SE2302', name: '软工2302', grade: 2023, majorId: 2 },
  { id: 5, code: 'BD2301', name: '大数据2301', grade: 2023, majorId: 3 },
  { id: 6, code: 'SE2401', name: '软工2401', grade: 2024, majorId: 2 },
];

const staff = [
  { id: 1, username: 'admin', realName: '系统管理员', role: 'ADMIN', staffNo: 'A0001', gender: 1, title: '教务管理员', majorId: null },
  { id: 2, username: 't_zhang', realName: '张明', role: 'TEACHER', staffNo: 'T2001', gender: 1, title: '教授', majorId: 1 },
  { id: 3, username: 't_li', realName: '李芳', role: 'TEACHER', staffNo: 'T2002', gender: 2, title: '副教授', majorId: 2 },
  { id: 4, username: 't_wang', realName: '王强', role: 'TEACHER', staffNo: 'T2003', gender: 1, title: '讲师', majorId: 3 },
  { id: 5, username: 't_chen', realName: '陈静', role: 'TEACHER', staffNo: 'T2004', gender: 2, title: '讲师', majorId: 1 },
  { id: 6, username: 'a_liu', realName: '刘洋', role: 'ASSISTANT', staffNo: 'A2024001', gender: 1, title: '硕士研究生助教', majorId: 1 },
  { id: 7, username: 'a_zhao', realName: '赵敏', role: 'ASSISTANT', staffNo: 'A2024002', gender: 2, title: '硕士研究生助教', majorId: 2 },
];

const studentNames = {
  1: ['林嘉诚', '苏婉清', '陈浩宇', '周雨桐', '黄俊杰', '吴思远', '郑雅婷', '徐子墨'],
  2: ['张博文', '李欣怡', '王梓涵', '刘明轩', '赵佳宁', '孙宇航', '胡晓彤', '郭一鸣'],
  3: ['何嘉豪', '高梦琪', '罗文博', '梁诗涵', '宋子豪', '谢雨欣', '唐睿哲', '许静怡'],
  4: ['邓超然', '冯可欣', '曹景行', '彭思雨', '曾令辉', '肖雨桐', '田皓轩', '董欣然'],
  5: ['袁子健', '蒋若曦', '余明哲', '杜语嫣', '叶星辰', '程紫萱', '魏嘉木', '姚可馨'],
  6: ['卢天宇', '蔡艺涵', '贾浩然', '丁诗琪', '严子昂', '沈依诺', '钟一诺', '崔佳琪'],
};

const students = [];
const classBaseId = { 1: 101, 2: 111, 3: 121, 4: 131, 5: 141, 6: 151 };
const classCodePrefix = { 1: '20230101', 2: '20230102', 3: '20230201', 4: '20230202', 5: '20230301', 6: '20240201' };
for (const c of classes) {
  studentNames[c.id].forEach((name, idx) => {
    const id = classBaseId[c.id] + idx;
    students.push({
      id,
      username: classCodePrefix[c.id] + pad(idx + 1),
      studentNo: classCodePrefix[c.id] + pad(idx + 1),
      realName: name,
      gender: idx % 2 === 0 ? 1 : 2,
      majorId: c.majorId,
      classId: c.id,
      email: `${classCodePrefix[c.id] + pad(idx + 1)}@stu.jxust.edu.cn`,
      phone: '138' + String(70000000 + id * 137).slice(0, 8),
    });
  });
}
const studentById = Object.fromEntries(students.map(s => [s.id, s]));
const classById = Object.fromEntries(classes.map(c => [c.id, c]));

const courses = [
  { id: 1, code: 'CS101', name: '程序设计基础', credit: 4.0, category: '专业必修', desc: '以 Java 语言为载体，讲授变量、控制结构、数组、方法与递归等程序设计基础。' },
  { id: 2, code: 'CS201', name: '数据结构与算法', credit: 4.0, category: '专业必修', desc: '线性表、栈与队列、树与二叉树、图、查找与排序等经典数据结构与算法分析。' },
  { id: 3, code: 'CS202', name: '计算机组成原理', credit: 4.0, category: '专业必修', desc: '数据表示、存储系统、指令系统与中央处理器等计算机硬件组成原理。' },
  { id: 4, code: 'CS301', name: '操作系统', credit: 4.0, category: '专业必修', desc: '进程与线程、死锁、内存管理、文件系统等操作系统核心机制。' },
  { id: 5, code: 'CS302', name: '数据库原理与应用', credit: 3.5, category: '专业必修', desc: '关系模型与 SQL、范式理论、事务并发控制与索引优化。' },
  { id: 6, code: 'CS303', name: '计算机网络', credit: 3.5, category: '专业必修', desc: '网络体系结构、网络层、传输层与应用层核心协议。' },
];

const kps = [
  [1, 1, '变量与数据类型'], [2, 1, '分支与循环'], [3, 1, '数组与字符串'], [4, 1, '函数与递归'],
  [5, 2, '线性表'], [6, 2, '栈与队列'], [7, 2, '树与二叉树'], [8, 2, '图'], [9, 2, '排序与查找'],
  [10, 3, '数据的表示'], [11, 3, '存储系统'], [12, 3, '指令系统'], [13, 3, '中央处理器'],
  [14, 4, '进程与线程'], [15, 4, '死锁'], [16, 4, '内存管理'], [17, 4, '文件系统'],
  [18, 5, '关系模型与SQL'], [19, 5, '范式与依赖'], [20, 5, '事务与并发'], [21, 5, '索引与优化'],
  [22, 6, '体系结构'], [23, 6, '网络层'], [24, 6, '传输层'], [25, 6, '应用层'],
].map(([id, courseId, name]) => ({ id, courseId, name, sort: (id - 1) % 5 }));

function opts(...pairs) {
  const arr = [];
  for (let i = 0; i < pairs.length; i += 2) arr.push({ key: pairs[i], text: pairs[i + 1] });
  return JSON.stringify(arr);
}

const questions = [
  // ===== 程序设计基础（课程1）=====
  { id: 1, courseId: 1, kp: 1, type: 'SINGLE', diff: 1, score: 5, stem: '在 Java 中，下列哪种基本数据类型占用 8 个字节？', options: opts('A', 'int', 'B', 'float', 'C', 'long', 'D', 'char'), answer: 'C', analysis: 'long 为 64 位即 8 字节；int 为 4 字节，float 为 4 字节，char 为 2 字节。' },
  { id: 2, courseId: 1, kp: 2, type: 'JUDGE', diff: 1, score: 5, stem: '在 Java 中，for 循环的循环体至少会被执行一次。', options: null, answer: 'F', analysis: 'for 循环先判断条件再执行循环体，条件一开始就不成立时一次也不会执行；do-while 循环才至少执行一次。' },
  { id: 3, courseId: 1, kp: 2, type: 'SINGLE', diff: 2, score: 5, stem: '执行以下代码后，变量 i 的值是？\nint i = 0;\nwhile (i < 5) { i += 2; }', options: opts('A', '4', 'B', '5', 'C', '6', 'D', '7'), answer: 'C', analysis: 'i 依次取 0、2、4、6，当 i=6 时条件 i<5 不成立，循环结束，因此 i=6。' },
  { id: 4, courseId: 1, kp: 3, type: 'MULTIPLE', diff: 2, score: 5, stem: '关于 Java 数组，下列说法正确的是？', options: opts('A', '数组长度在创建后不可改变', 'B', '数组下标从 1 开始', 'C', '可以通过 length 属性获取数组长度', 'D', '数组元素可以是基本类型，也可以是引用类型'), answer: 'ACD', analysis: 'Java 数组下标从 0 开始，长度固定，通过 length 属性获取，元素既可以是基本类型也可以是引用类型。' },
  { id: 5, courseId: 1, kp: 4, type: 'SHORT', diff: 2, score: 8, stem: '简述递归函数必须满足的两个基本要素，并说明缺少任一要素会导致什么问题。', options: null, answer: '递归出口（终止条件）与递归调用（问题规模不断缩小）。缺少终止条件会无限递归导致栈溢出；缺少递归调用则无法把问题分解为更小的同类子问题。', analysis: '评分要点：① 终止条件 ② 递归调用/规模缩小 ③ 缺少终止条件的后果 ④ 递归的意义。' },
  { id: 6, courseId: 1, kp: 4, type: 'CODE', diff: 3, score: 10, language: 'Java', stem: '编写一个 Java 方法 public static int fib(int n)，使用递归计算斐波那契数列第 n 项（规定 F(0)=0，F(1)=1），并简要说明该实现的时间复杂度。', options: null, answer: 'public static int fib(int n) {\n    if (n <= 1) return n;\n    return fib(n - 1) + fib(n - 2);\n}\n时间复杂度 O(2^n)，空间复杂度 O(n)（递归栈深度）。', analysis: '评分要点：递归出口正确（n<=1 返回 n）；递推式正确；能指出时间复杂度为指数级。' },
  { id: 7, courseId: 1, kp: 1, type: 'JUDGE', diff: 1, score: 5, stem: 'Java 中 int 类型的取值范围与运行平台无关，始终是 32 位有符号整数。', options: null, answer: 'T', analysis: 'Java 基本数据类型的位数由语言规范固定，int 始终为 32 位有符号整数，取值范围 -2^31 ~ 2^31-1。' },
  { id: 8, courseId: 1, kp: 4, type: 'SINGLE', diff: 2, score: 5, stem: '关于 Java 方法重载（Overload），下列说法正确的是？', options: opts('A', '重载方法必须具有不同的返回值类型', 'B', '重载方法必须具有不同的参数列表', 'C', '重载只能发生在不同的类中', 'D', '重载方法的访问权限必须相同'), answer: 'B', analysis: '方法重载要求同一类中方法名相同而参数列表不同（参数个数、类型或顺序不同），与返回值类型和访问权限无关。' },

  // ===== 数据结构与算法（课程2）=====
  { id: 9, courseId: 2, kp: 5, type: 'SINGLE', diff: 1, score: 5, stem: '在长度为 n 的顺序表中，在第 i 个位置（1 ≤ i ≤ n）插入一个元素，需要向后移动多少个元素？', options: opts('A', 'n - i', 'B', 'n - i + 1', 'C', 'n - i - 1', 'D', 'i'), answer: 'B', analysis: '原来第 i 个到第 n 个元素共 n-i+1 个都要依次后移一位。' },
  { id: 10, courseId: 2, kp: 6, type: 'SINGLE', diff: 2, score: 5, stem: '元素 1、2、3、4 依次入栈，入栈过程中允许出栈，则下列不可能出现的出栈序列是？', options: opts('A', '1, 2, 3, 4', 'B', '4, 3, 2, 1', 'C', '3, 1, 2, 4', 'D', '2, 3, 4, 1'), answer: 'C', analysis: '若 3 先出栈，此时栈内自底向上为 1、2，栈顶是 2，因此 1 不可能先于 2 出栈。' },
  { id: 11, courseId: 2, kp: 6, type: 'JUDGE', diff: 1, score: 5, stem: '循环队列使用数组实现时，通常牺牲一个存储单元来区分队空与队满。', options: null, answer: 'T', analysis: '常见做法是约定“队头指针在队尾指针的下一个位置时队满”，从而空出一个单元区分队空与队满。' },
  { id: 12, courseId: 2, kp: 7, type: 'MULTIPLE', diff: 2, score: 5, stem: '关于二叉树的遍历，下列说法正确的是？', options: opts('A', '对二叉搜索树进行中序遍历可以得到递增序列', 'B', '已知前序遍历序列和中序遍历序列可以唯一确定一棵二叉树', 'C', '层序遍历通常借助队列实现', 'D', '后序遍历首先访问根结点'), answer: 'ABC', analysis: '后序遍历的顺序是“左子树—右子树—根”，根结点最后访问；前序+中序、后序+中序均可唯一确定二叉树。' },
  { id: 13, courseId: 2, kp: 7, type: 'SINGLE', diff: 2, score: 5, stem: '一棵有 8 个结点的完全二叉树按层序从 1 开始编号，则编号为 4 的结点的左孩子编号是？', options: opts('A', '7', 'B', '8', 'C', '9', 'D', '10'), answer: 'B', analysis: '完全二叉树中编号为 i 的结点左孩子编号为 2i，2×4=8 ≤ 8，存在。' },
  { id: 14, courseId: 2, kp: 9, type: 'SHORT', diff: 2, score: 8, stem: '简述快速排序的基本思想，并说明其平均时间复杂度和最坏时间复杂度（说明最坏情况出现的条件）。', options: null, answer: '快速排序采用分治思想：选取一个基准元素，通过一趟划分将序列分成左右两部分，使左部分元素不大于基准、右部分元素不小于基准，然后递归地对左右子区间进行排序。平均时间复杂度为 O(n log n)；当序列基本有序且取首元素为基准时，划分极不平衡，退化为最坏时间复杂度 O(n^2)。', analysis: '评分要点：分治/划分思想；平均 O(n log n)；最坏 O(n^2) 及出现条件。' },
  { id: 15, courseId: 2, kp: 8, type: 'CODE', diff: 3, score: 10, language: 'Java', stem: '用 Java 实现无向图的邻接表存储，并编写方法 public boolean hasEdge(int u, int v) 判断顶点 u 与 v 之间是否存在边（顶点编号 0 ~ n-1）。', options: null, answer: '使用 List<List<Integer>> 或 List<Set<Integer>> 保存每个顶点的邻接点，addEdge 时在 u、v 的邻接表中互相添加；hasEdge 直接检查 u 的邻接表中是否包含 v。时间复杂度 O(deg(u))。', analysis: '评分要点：邻接表结构定义正确；无向边双向添加；hasEdge 判断逻辑正确；无自环/重复边处理更佳。' },
  { id: 16, courseId: 2, kp: 9, type: 'SINGLE', diff: 3, score: 5, stem: '对序列 {49, 38, 65, 97, 76, 13, 27, 49} 进行一趟快速排序（以第一个元素 49 为基准，采用挖坑法），划分完成后基准元素所在位置的下标（从 0 开始）是？', options: opts('A', '2', 'B', '3', 'C', '4', 'D', '5'), answer: 'B', analysis: '挖坑法一趟划分：{27, 38, 13, 49, 76, 97, 65, 49}，基准 49 落在下标 3 的位置，左边均 ≤49，右边均 ≥49。' },
  { id: 17, courseId: 2, kp: 8, type: 'JUDGE', diff: 1, score: 5, stem: '具有 n 个顶点的无向连通图至少需要 n - 1 条边。', options: null, answer: 'T', analysis: 'n 个顶点的无向连通图至少是一棵生成树，恰好包含 n-1 条边。' },

  // ===== 计算机组成原理（课程3）=====
  { id: 18, courseId: 3, kp: 10, type: 'SINGLE', diff: 1, score: 5, stem: '8 位补码能够表示的整数范围为？', options: opts('A', '-128 ~ 127', 'B', '-127 ~ 127', 'C', '-128 ~ 128', 'D', '-127 ~ 128'), answer: 'A', analysis: '8 位补码的表示范围是 -2^7 ~ 2^7-1，即 -128 ~ 127，其中 -128 没有对应的原码和反码。' },
  { id: 19, courseId: 3, kp: 11, type: 'JUDGE', diff: 1, score: 5, stem: 'Cache 与主存之间的地址映射由硬件自动完成，对程序员是透明的。', options: null, answer: 'T', analysis: 'Cache 的地址映射、替换与写回策略均由硬件实现，程序员无需显式管理。' },
  { id: 20, courseId: 3, kp: 11, type: 'SINGLE', diff: 2, score: 5, stem: '某计算机主存容量为 4GB，按字节编址，则主存地址至少需要多少位？', options: opts('A', '30', 'B', '31', 'C', '32', 'D', '34'), answer: 'C', analysis: '4GB = 2^2 × 2^30 B = 2^32 B，按字节编址需要 32 位地址。' },
  { id: 21, courseId: 3, kp: 12, type: 'MULTIPLE', diff: 2, score: 5, stem: '关于精简指令系统计算机（RISC）的特点，下列说法正确的是？', options: opts('A', '指令数量少、指令格式规整', 'B', '只有 Load/Store 指令可以访问存储器', 'C', '控制器大量采用微程序实现', 'D', '通用寄存器数量较多'), answer: 'ABD', analysis: 'RISC 指令少而规整、采用 Load/Store 结构、寄存器多，控制器多采用硬布线逻辑；微程序控制是 CISC 的典型特征。' },
  { id: 22, courseId: 3, kp: 13, type: 'SHORT', diff: 2, score: 6, stem: '简述 CPU 中程序计数器（PC）和指令寄存器（IR）的作用。', options: null, answer: 'PC 存放下一条将要执行指令的地址，取指后自动递增（或加上指令长度），保证程序顺序执行；IR 存放当前正在执行的指令，其操作码字段送译码器分析，地址码字段送地址形成部件。', analysis: '评分要点：PC 存下一条指令地址并自动更新；IR 存放当前指令供译码执行。' },

  // ===== 操作系统（课程4）=====
  { id: 23, courseId: 4, kp: 14, type: 'SINGLE', diff: 1, score: 5, stem: '下列进程状态转换中，不可能直接发生的是？', options: opts('A', '运行态 → 就绪态', 'B', '运行态 → 阻塞态', 'C', '阻塞态 → 运行态', 'D', '阻塞态 → 就绪态'), answer: 'C', analysis: '阻塞态必须先将进程唤醒进入就绪态，再由调度程序选中后才能进入运行态，不能直接转换。' },
  { id: 24, courseId: 4, kp: 15, type: 'MULTIPLE', diff: 2, score: 5, stem: '产生死锁的四个必要条件是？', options: opts('A', '互斥条件', 'B', '请求与保持条件', 'C', '不可剥夺条件', 'D', '循环等待条件'), answer: 'ABCD', analysis: '死锁的四个必要条件：互斥、请求与保持、不可剥夺、循环等待，四者同时成立才可能发生死锁。' },
  { id: 25, courseId: 4, kp: 15, type: 'JUDGE', diff: 1, score: 5, stem: '银行家算法用于死锁的避免，而不是死锁的检测。', options: null, answer: 'T', analysis: '银行家算法在资源分配前判断系统是否处于安全状态，属于死锁避免策略；死锁检测依赖资源分配图化简等方法。' },
  { id: 26, courseId: 4, kp: 16, type: 'SINGLE', diff: 2, score: 5, stem: '页面大小为 1KB，逻辑地址为 2500（十进制），则页号和页内偏移分别是？', options: opts('A', '2, 372', 'B', '2, 452', 'C', '2, 500', 'D', '3, 372'), answer: 'B', analysis: '1KB=1024B，2500 ÷ 1024 = 2 余 452，因此页号为 2，页内偏移为 452。' },
  { id: 27, courseId: 4, kp: 16, type: 'SHORT', diff: 2, score: 6, stem: '简述页面置换算法 LRU 的基本思想，并说明其依据的原理。', options: null, answer: 'LRU（最近最久未使用）算法在选择被置换页面时，淘汰最近最长时间未被访问过的页面。其依据是程序访问的局部性原理：最近刚被访问的页面在不久的将来更可能被再次访问。实现上可为每个页面维护上次访问时间，或用栈记录访问顺序。', analysis: '评分要点：淘汰最久未访问页面；局部性原理；可补充实现方式。' },
  { id: 28, courseId: 4, kp: 17, type: 'SINGLE', diff: 2, score: 5, stem: '在 UNIX 文件系统中，用于集中存放文件属性信息（如权限、大小、块地址等）的数据结构是？', options: opts('A', '目录项', 'B', '索引节点 inode', 'C', '超级块', 'D', '页表'), answer: 'B', analysis: 'inode 保存文件的元数据与数据块索引信息；目录项保存文件名与 inode 号的映射；超级块描述文件系统整体信息。' },

  // ===== 数据库原理与应用（课程5）=====
  { id: 29, courseId: 5, kp: 18, type: 'SINGLE', diff: 1, score: 5, stem: '在 SQL 查询中，用于对 GROUP BY 分组后的结果进行筛选的子句是？', options: opts('A', 'WHERE', 'B', 'HAVING', 'C', 'ORDER BY', 'D', 'GROUP BY'), answer: 'B', analysis: 'WHERE 在分组前筛选行；HAVING 在分组后筛选分组结果，通常与聚合函数一起使用。' },
  { id: 30, courseId: 5, kp: 19, type: 'JUDGE', diff: 1, score: 5, stem: '若关系模式 R 满足第三范式（3NF），则它一定满足第二范式（2NF）。', options: null, answer: 'T', analysis: '3NF 要求先满足 1NF 和 2NF，再消除非主属性对码的传递函数依赖，因此 3NF 必然满足 2NF。' },
  { id: 31, courseId: 5, kp: 20, type: 'MULTIPLE', diff: 2, score: 5, stem: '数据库事务的 ACID 特性包括？', options: opts('A', '原子性（Atomicity）', 'B', '一致性（Consistency）', 'C', '隔离性（Isolation）', 'D', '持久性（Durability）'), answer: 'ABCD', analysis: 'ACID 即原子性、一致性、隔离性、持久性，是事务正确执行的四个基本特性。' },
  { id: 32, courseId: 5, kp: 20, type: 'SINGLE', diff: 2, score: 5, stem: '事务 T1 读取了事务 T2 尚未提交的修改数据，这属于哪种并发问题？', options: opts('A', '丢失修改', 'B', '读脏数据', 'C', '不可重复读', 'D', '幻读'), answer: 'B', analysis: '读取未提交数据即为“脏读”（读脏数据）；若 T2 回滚，T1 读到的数据就是无效的。' },
  { id: 33, courseId: 5, kp: 21, type: 'SHORT', diff: 2, score: 6, stem: '简述数据库索引的作用，并说明为什么不应在表的每一列上都建立索引。', options: null, answer: '索引可以加快查询、排序、分组与连接操作，避免全表扫描，唯一索引还能保证数据唯一性。但索引需要占用额外的存储空间，且插入、删除、修改数据时必须同步维护索引，索引过多会显著降低写入性能，因此应只为高频查询条件和连接列建立必要索引。', analysis: '评分要点：加速查询（避免全表扫描）与约束作用；存储开销；写操作维护成本；索引并非越多越好。' },
  { id: 34, courseId: 5, kp: 18, type: 'CODE', diff: 3, score: 10, language: 'SQL', stem: '已知学生表 student(id, name, age, major_id) 和成绩表 score(id, student_id, course_id, grade)。请写出一条 SQL，查询每个专业（major_id）的平均成绩，并按平均成绩降序排列。', options: null, answer: 'SELECT s.major_id, AVG(sc.grade) AS avg_grade\nFROM student s\nJOIN score sc ON sc.student_id = s.id\nGROUP BY s.major_id\nORDER BY avg_grade DESC;', analysis: '评分要点：正确连接两表；按 major_id 分组；使用 AVG 聚合；按别名降序排序。' },

  // ===== 计算机网络（课程6）=====
  { id: 35, courseId: 6, kp: 24, type: 'SINGLE', diff: 1, score: 5, stem: '下列哪个协议工作在传输层？', options: opts('A', 'IP', 'B', 'TCP', 'C', 'HTTP', 'D', 'ARP'), answer: 'B', analysis: 'TCP 是传输层协议；IP 和 ARP 属于网络层（ARP 用于 IP→MAC 解析），HTTP 是应用层协议。' },
  { id: 36, courseId: 6, kp: 24, type: 'JUDGE', diff: 1, score: 5, stem: 'TCP 是面向连接的可靠传输协议，UDP 是无连接的不可靠传输协议。', options: null, answer: 'T', analysis: 'TCP 通过三次握手建立连接，提供确认、重传、流量控制与拥塞控制；UDP 不建立连接，尽最大努力交付。' },
  { id: 37, courseId: 6, kp: 24, type: 'SINGLE', diff: 2, score: 5, stem: 'TCP 三次握手过程中，第二次握手报文段的标志位是？', options: opts('A', 'SYN=1, ACK=0', 'B', 'SYN=1, ACK=1', 'C', 'SYN=0, ACK=1', 'D', 'FIN=1, ACK=1'), answer: 'B', analysis: '第二次握手由服务器发送 SYN=1、ACK=1 的报文段，既确认客户端请求，又同步自己的初始序号。' },
  { id: 38, courseId: 6, kp: 25, type: 'MULTIPLE', diff: 2, score: 5, stem: '下列关于 DNS 协议的说法，正确的是？', options: opts('A', 'DNS 主要用于将域名解析为 IP 地址', 'B', 'DNS 查询默认使用 UDP 53 端口', 'C', 'DNS 只能使用 UDP，不能使用 TCP', 'D', '根域名服务器保存了所有域名的权威记录'), answer: 'AB', analysis: 'DNS 默认使用 UDP 53 端口，区域传送和响应超过长度限制时会使用 TCP 53；根域名服务器只保存顶级域服务器的信息，并不保存所有域名的权威记录。' },
  { id: 39, courseId: 6, kp: 23, type: 'SHORT', diff: 2, score: 6, stem: '简述 IP 地址与 MAC 地址的区别，并说明 ARP 协议的作用。', options: null, answer: 'IP 地址是网络层的逻辑地址，用于跨网络寻址和路由选择；MAC 地址是数据链路层的物理地址，固化在网卡中，用于同一链路上帧的交付。ARP 协议根据目标 IP 地址查询其对应的 MAC 地址，从而完成数据链路层帧的封装。', analysis: '评分要点：IP 为逻辑地址/网络层/可路由；MAC 为物理地址/链路层/本地交付；ARP 由 IP 查 MAC。' },
];

// 主观题参考答案文本（用于种子作答）
const subjectiveSample = {
  5: '递归必须包含终止条件和递归调用两个要素。终止条件决定何时停止递归；递归调用把原问题分解为规模更小的同类子问题。若缺少终止条件，会无限递归导致栈溢出；若缺少递归调用，则无法拆分问题。',
  6: 'public static int fib(int n) {\n    if (n <= 1) return n;\n    return fib(n - 1) + fib(n - 2);\n}\n该递归实现的时间复杂度为 O(2^n)，空间复杂度为 O(n)。',
  14: '快速排序采用分治思想：选取一个基准元素，通过一趟划分把序列分成左右两部分，使左部分都不大于基准、右部分都不小于基准，然后递归地对左右两个子区间排序。平均时间复杂度为 O(n log n)；当序列基本有序且取第一个元素为基准时，划分极不平衡，退化为最坏时间复杂度 O(n^2)。',
  15: 'class Graph {\n    private List<List<Integer>> adj;\n    public Graph(int n) {\n        adj = new ArrayList<>();\n        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());\n    }\n    public void addEdge(int u, int v) {\n        adj.get(u).add(v);\n        adj.get(v).add(u);\n    }\n    public boolean hasEdge(int u, int v) {\n        return adj.get(u).contains(v);\n    }\n}',
  22: '程序计数器 PC 存放下一条将要执行指令的地址，取指后自动递增，保证程序顺序执行；指令寄存器 IR 存放当前正在执行的指令，操作码送译码器分析，地址码送地址形成部件。',
  27: 'LRU 即最近最久未使用算法，在需要置换页面时，选择最近最长时间没有被访问过的页面予以淘汰。其依据是程序访问的局部性原理：最近刚被访问的页面在不久的将来更可能被再次访问。实现上可为每个页面维护最近访问时间戳，或用栈记录访问顺序。',
  33: '索引可以加快查询、排序、分组和连接操作，避免全表扫描。但索引会占用额外存储空间，且插入、删除、更新数据时需要维护索引，索引过多会降低写入性能，因此只需为高频查询条件和连接列建立必要索引。',
  34: 'SELECT s.major_id, AVG(sc.grade) AS avg_grade\nFROM student s\nJOIN score sc ON sc.student_id = s.id\nGROUP BY s.major_id\nORDER BY avg_grade DESC;',
  39: 'IP 地址是网络层的逻辑地址，用于跨网络寻址和路由选择；MAC 地址是数据链路层的物理地址，用于同一链路内帧的传送。ARP 协议根据目标 IP 地址查询对应的 MAC 地址，以便封装数据链路层帧。',
};

// ---------- 教学班 ----------
const teachClasses = [
  { id: 1, code: 'TC2026-CS201-01', name: '数据结构与算法（计科2301-2302）', courseId: 2, semester: '2026-2027-1', teacherId: 2, assistantId: 6, clazzIds: [1, 2] },
  { id: 2, code: 'TC2026-CS101-01', name: '程序设计基础（软工2301-2302）', courseId: 1, semester: '2026-2027-1', teacherId: 3, assistantId: 7, clazzIds: [3, 4] },
  { id: 3, code: 'TC2026-CS301-01', name: '操作系统（计科2301）', courseId: 4, semester: '2026-2027-1', teacherId: 5, assistantId: 6, clazzIds: [1] },
  { id: 4, code: 'TC2026-CS302-01', name: '数据库原理与应用（软工2301）', courseId: 5, semester: '2026-2027-1', teacherId: 4, assistantId: null, clazzIds: [3] },
  { id: 5, code: 'TC2025-CS303-01', name: '计算机网络（大数据2301）', courseId: 6, semester: '2025-2026-1', teacherId: 2, assistantId: null, clazzIds: [5] },
  { id: 6, code: 'TC2025-CS202-01', name: '计算机组成原理（软工2401）', courseId: 3, semester: '2025-2026-1', teacherId: 5, assistantId: 7, clazzIds: [6] },
];
for (const tc of teachClasses) {
  tc.studentIds = students.filter(s => tc.clazzIds.includes(s.classId)).map(s => s.id);
}
const tcById = Object.fromEntries(teachClasses.map(t => [t.id, t]));

// ---------- 作业 ----------
const all16 = tcById[1].studentIds; // 仅限教学班1（计科2301-2302）的 16 名学生
const a = (id, tcId, title, desc, start, deadline, allowLate, penalty, status, publishedAt, items, plan) =>
  ({ id, tcId, title, desc, start, deadline, allowLate, penalty, status, publishedAt, items, plan });

const assignments = [
  a(1, 1, '第一章 线性表与栈队列练习', '涵盖线性表、栈与队列、二叉树遍历与简单排序，题型包括选择、判断、简答。',
    '2026-10-08 08:00:00', '2026-10-15 23:59:59', 0, 0, 'CLOSED', '2026-10-08 07:30:00',
    [[9, 10], [10, 10], [11, 10], [12, 15], [14, 25], [16, 15], [17, 15]],
    { graded: all16, late: [], pending: [], draft: [], none: [] }),
  a(2, 1, '第二章 树与图专题', '重点考查二叉树性质、图与快速排序，允许迟交（扣 20%）。',
    '2026-11-20 08:00:00', '2026-11-30 23:59:59', 1, 20, 'CLOSED', '2026-11-20 07:40:00',
    [[13, 10], [12, 15], [15, 25], [14, 25], [17, 10], [9, 15]],
    { graded: [101, 102, 103, 104, 105, 106, 107, 108, 111, 112, 113, 114], late: [101, 105], pending: [115, 116], draft: [], none: [117, 118] }),
  a(3, 1, '第三章 查找与排序综合测验', '综合测验：包含单选、判断、多选、简答与编程题，允许迟交（扣 10%）。',
    '2026-12-20 08:00:00', '2026-12-28 23:59:59', 1, 10, 'PUBLISHED', '2026-12-20 07:50:00',
    [[16, 20], [17, 10], [14, 25], [15, 25], [10, 10], [11, 10]],
    { graded: [], late: [], pending: [105, 106, 111, 112], draft: [107, 108, 113], none: [101, 102, 103, 104, 114, 115, 116, 117, 118] }),

  a(4, 2, 'Java 基础语法专项练习', '覆盖数据类型、分支循环、数组与递归基础，适合阶段性巩固。',
    '2026-10-10 08:00:00', '2026-10-18 23:59:59', 0, 0, 'CLOSED', '2026-10-10 07:35:00',
    [[1, 10], [2, 10], [3, 15], [4, 15], [7, 10], [8, 15], [5, 25]],
    { graded: [121, 122, 123, 124, 125, 126, 127, 128, 131, 132, 133, 134, 135, 136, 137, 138], late: [], pending: [], draft: [], none: [] }),
  a(5, 2, '方法与递归编程实训', '含简答与代码题，请用 Java 完成递归方法并分析复杂度。允许迟交（扣 15%）。',
    '2026-12-15 08:00:00', '2026-12-30 23:59:59', 1, 15, 'PUBLISHED', '2026-12-15 08:05:00',
    [[5, 20], [6, 30], [8, 15], [3, 15], [2, 10], [1, 10]],
    { graded: [121, 122, 123], late: [], pending: [124, 125, 126, 127, 128, 131, 132], draft: [], none: [133, 134, 135, 136, 137, 138] }),
  a(6, 2, '期末模拟卷（草稿）', '教研组内部拟定的期末模拟题，尚未发布。',
    '2026-12-28 08:00:00', '2027-01-05 23:59:59', 1, 10, 'DRAFT', null,
    [[6, 40], [5, 30], [4, 30]],
    { graded: [], late: [], pending: [], draft: [], none: [] }),

  a(7, 3, '进程与死锁单元作业', '考查进程状态转换、死锁必要条件与银行家算法、分页地址计算与 inode。',
    '2026-10-20 08:00:00', '2026-10-28 23:59:59', 0, 0, 'CLOSED', '2026-10-20 07:30:00',
    [[23, 15], [24, 20], [25, 15], [26, 20], [28, 10], [27, 20]],
    { graded: [101, 102, 103, 104, 105, 106, 107, 108], late: [], pending: [], draft: [], none: [] }),
  a(8, 3, '存储管理与文件系统测验', '包含页面置换 LRU 简答与分页计算，允许迟交（扣 10%）。',
    '2026-12-18 08:00:00', '2026-12-27 23:59:59', 1, 10, 'PUBLISHED', '2026-12-18 08:00:00',
    [[26, 20], [27, 30], [28, 20], [23, 15], [25, 15]],
    { graded: [101, 102, 103], late: [], pending: [104, 105], draft: [], none: [106, 107, 108] }),

  a(9, 4, 'SQL 与事务基础', '考查 SQL 分组筛选、范式、事务 ACID 与并发问题。',
    '2026-10-25 08:00:00', '2026-11-03 23:59:59', 0, 0, 'CLOSED', '2026-10-25 07:30:00',
    [[29, 15], [30, 15], [31, 20], [32, 20], [34, 30]],
    { graded: [121, 122, 123, 124, 125, 126, 127, 128], late: [], pending: [], draft: [], none: [] }),
  a(10, 4, '范式与索引优化', '含索引优化简答与 SQL 编写，允许迟交（扣 10%）。',
    '2026-12-16 08:00:00', '2026-12-26 23:59:59', 1, 10, 'PUBLISHED', '2026-12-16 07:45:00',
    [[33, 30], [29, 20], [30, 20], [34, 30]],
    { graded: [121, 122], late: [], pending: [123, 124, 125], draft: [], none: [126, 127, 128] }),

  a(11, 5, '网络体系结构综合练习', '覆盖传输层 TCP/UDP、三次握手、DNS 与 ARP 协议。',
    '2025-11-10 08:00:00', '2025-11-20 23:59:59', 0, 0, 'CLOSED', '2025-11-10 07:30:00',
    [[35, 15], [36, 15], [37, 20], [38, 20], [39, 30]],
    { graded: [141, 142, 143, 144, 145, 146, 147, 148], late: [], pending: [], draft: [], none: [] }),

  a(12, 6, '数据表示与存储系统', '考查补码范围、Cache 映射、主存地址位数、RISC 特点与 PC/IR。',
    '2025-11-15 08:00:00', '2025-11-25 23:59:59', 0, 0, 'CLOSED', '2025-11-15 07:30:00',
    [[18, 20], [19, 15], [20, 20], [21, 20], [22, 25]],
    { graded: [151, 152, 153, 154, 155, 156, 157, 158], late: [], pending: [], draft: [], none: [] }),
];

// ---------- 自动判分（与后端逻辑保持一致） ----------
function norm(type, raw) {
  if (raw === null || raw === undefined) return '';
  const s = String(raw).trim().toUpperCase();
  if (type === 'JUDGE') return s === 'T' || s === 'TRUE' ? 'T' : (s === 'F' || s === 'FALSE' ? 'F' : '');
  if (type === 'MULTIPLE') return [...new Set(s.split('').filter(c => c >= 'A' && c <= 'Z'))].sort().join('');
  return s;
}
function objectiveScore(type, correct, stuRaw, max) {
  const std = norm(type, correct);
  const stu = norm(type, stuRaw);
  if (!stu) return 0;
  if (type === 'MULTIPLE') {
    if ([...stu].some(c => !std.includes(c))) return 0;
    if (stu === std) return max;
    return Math.round(max * stu.length / std.length * 10) / 10;
  }
  return stu === std ? max : 0;
}
function objectiveCorrect(type, correct, stuRaw) {
  const std = norm(type, correct);
  const stu = norm(type, stuRaw);
  if (type === 'MULTIPLE') {
    if (!stu || [...stu].some(c => !std.includes(c))) return false;
    return stu === std;
  }
  return stu !== '' && stu === std;
}
function penalty(raw, late, pct) {
  const v = late ? raw * (100 - pct) / 100 : raw;
  return Math.round(v * 10) / 10;
}

// 学生能力值（用于生成贴近真实分布的作答）
function abilityOf(studentId) {
  if (studentId === 101) return 0.62;
  if (studentId === 103) return 0.9;
  if (studentId === 121) return 0.84;
  return 0.58 + ((studentId * 37) % 36) / 100;
}

function randomObjAnswer(q, p) {
  if (q.type === 'JUDGE') {
    if (rng() < p) return q.answer;
    return q.answer === 'T' ? 'F' : 'T';
  }
  const keys = JSON.parse(q.options).map(o => o.key);
  if (q.type === 'SINGLE') {
    if (rng() < p) return q.answer;
    const wrong = keys.filter(k => k !== q.answer);
    return wrong[randInt(0, wrong.length - 1)];
  }
  // MULTIPLE
  const ans = q.answer.split('');
  const r = rng();
  if (r < p) return q.answer;
  if (r < p + (1 - p) * 0.55) {
    const drop = ans[randInt(0, ans.length - 1)];
    const partial = ans.filter(c => c !== drop).join('');
    return partial || ans[0];
  }
  const wrongKeys = keys.filter(k => !ans.includes(k));
  if (wrongKeys.length > 0) {
    return [...ans.slice(0, Math.max(1, ans.length - 1)), wrongKeys[0]].sort().join('');
  }
  return ans.slice(0, 1).join('');
}

const subjectiveComments = (ratio, rngv) => {
  if (ratio >= 0.9) return rngv < 0.5 ? '思路清晰，要点完整，继续保持。' : '回答完整，表述准确。';
  if (ratio >= 0.75) return '回答较完整，个别要点可再补充。';
  if (ratio >= 0.6) return '基本正确，部分要点表述不够准确。';
  return '要点缺失较多，请复习相关知识点后整理错题。';
};

// ---------- 生成 SQL ----------
const out = [];
const line = (s = '') => out.push(s);
line('-- ============================================================');
line('-- 码上作业（CodeHive）测试数据 —— 由 sql/generate_seed.js 生成，请勿手工修改');
line('-- 所有账号默认密码：123456');
line('-- 演示账号：管理员 admin / 教师 t_zhang / 助教 a_liu / 学生 2023010101');
line('-- ============================================================');
line('USE online_homework;');
line('SET NAMES utf8mb4;');
line('SET FOREIGN_KEY_CHECKS = 0;');
line('TRUNCATE TABLE notification; TRUNCATE TABLE grade_log; TRUNCATE TABLE appeal;');
line('TRUNCATE TABLE submission_answer; TRUNCATE TABLE submission; TRUNCATE TABLE assignment_question;');
line('TRUNCATE TABLE assignment; TRUNCATE TABLE question; TRUNCATE TABLE knowledge_point;');
line('TRUNCATE TABLE teach_class_student; TRUNCATE TABLE teach_class_clazz; TRUNCATE TABLE teach_class;');
line('TRUNCATE TABLE course; TRUNCATE TABLE sys_user; TRUNCATE TABLE clazz; TRUNCATE TABLE major;');
line('SET FOREIGN_KEY_CHECKS = 1;');
line();

// 专业
line('-- 1. 专业');
line('INSERT INTO major(id, code, name, college) VALUES');
line(majors.map(m => `(${m.id}, ${q(m.code)}, ${q(m.name)}, ${q(m.college)})`).join(',\n') + ';');
line();

// 班级
line('-- 2. 班级');
line('INSERT INTO clazz(id, code, name, grade, major_id) VALUES');
line(classes.map(c => `(${c.id}, ${q(c.code)}, ${q(c.name)}, ${c.grade}, ${c.majorId})`).join(',\n') + ';');
line();

// 用户
line('-- 3. 用户（管理员 / 教师 / 助教 / 学生，默认密码 123456）');
line('INSERT INTO sys_user(id, username, password, real_name, role, student_no, staff_no, gender, email, phone, major_id, class_id, title, status) VALUES');
const userRows = [];
for (const u of staff) {
  userRows.push(`(${u.id}, ${q(u.username)}, ${q(PWD)}, ${q(u.realName)}, ${q(u.role)}, NULL, ${q(u.staffNo)}, ${u.gender}, ${q(u.username + '@jxust.edu.cn')}, ${q('139' + String(70000000 + u.id * 991).slice(0, 8))}, ${u.majorId === null ? 'NULL' : u.majorId}, NULL, ${q(u.title)}, 1)`);
}
for (const s of students) {
  userRows.push(`(${s.id}, ${q(s.username)}, ${q(PWD)}, ${q(s.realName)}, 'STUDENT', ${q(s.studentNo)}, NULL, ${s.gender}, ${q(s.email)}, ${q(s.phone)}, ${s.majorId}, ${s.classId}, NULL, 1)`);
}
line(userRows.join(',\n') + ';');
line();

// 课程
line('-- 4. 课程');
line('INSERT INTO course(id, code, name, credit, category, description) VALUES');
line(courses.map(c => `(${c.id}, ${q(c.code)}, ${q(c.name)}, ${f1(c.credit)}, ${q(c.category)}, ${q(c.desc)})`).join(',\n') + ';');
line();

// 教学班
line('-- 5. 教学班');
line('INSERT INTO teach_class(id, code, name, course_id, semester, teacher_id, assistant_id, status) VALUES');
line(teachClasses.map(t => `(${t.id}, ${q(t.code)}, ${q(t.name)}, ${t.courseId}, ${q(t.semester)}, ${t.teacherId}, ${t.assistantId === null ? 'NULL' : t.assistantId}, 1)`).join(',\n') + ';');
line();
line('-- 6. 教学班-行政班');
line('INSERT INTO teach_class_clazz(teach_class_id, clazz_id) VALUES');
const tccRows = [];
for (const t of teachClasses) for (const cid of t.clazzIds) tccRows.push(`(${t.id}, ${cid})`);
line(tccRows.join(',\n') + ';');
line();
line('-- 7. 教学班-学生名单');
line('INSERT INTO teach_class_student(teach_class_id, student_id) VALUES');
const tcsRows = [];
for (const t of teachClasses) for (const sid of t.studentIds) tcsRows.push(`(${t.id}, ${sid})`);
line(tcsRows.join(',\n') + ';');
line();

// 知识点
line('-- 8. 知识点');
line('INSERT INTO knowledge_point(id, course_id, name, description, sort_order) VALUES');
line(kps.map(k => `(${k.id}, ${k.courseId}, ${q(k.name)}, ${q(`${courses.find(c => c.id === k.courseId).name} - ${k.name}`)}, ${k.sort + 1})`).join(',\n') + ';');
line();

// 题库
const kpById = Object.fromEntries(kps.map(k => [k.id, k]));
line('-- 9. 题库（39 道题，覆盖 5 种题型、6 门课程、25 个知识点）');
line('INSERT INTO question(id, course_id, knowledge_point_id, type, difficulty, stem, options_json, answer, analysis, default_score, language, created_by) VALUES');
line(questions.map(qq => {
  const creator = [1, 2, 4].includes(qq.courseId) ? 2 : 5; // 张明 / 陈静 等教师创建
  const createdBy = qq.courseId === 2 ? 2 : qq.courseId === 1 ? 3 : qq.courseId === 5 ? 4 : qq.courseId === 4 ? 5 : qq.courseId === 3 ? 5 : 2;
  return `(${qq.id}, ${qq.courseId}, ${qq.kp}, ${q(qq.type)}, ${qq.diff}, ${q(qq.stem)}, ${q(qq.options)}, ${q(qq.answer)}, ${q(qq.analysis)}, ${f1(qq.score)}, ${qq.language ? q(qq.language) : 'NULL'}, ${createdBy})`;
}).join(',\n') + ';');
line();

const qById = Object.fromEntries(questions.map(qq => [qq.id, qq]));

// ---------- 作业、题目快照、提交、作答、日志、通知 ----------
let aqIdSeq = 1;
let subIdSeq = 1;
let ansIdSeq = 1;
let logIdSeq = 1;
let notifIdSeq = 1;
let appealIdSeq = 1;

const assignmentRows = [];
const aqRows = [];
const subRows = [];
const ansRows = [];
const logRows = [];
const notifRows = [];
const appealRows = [];

const aqLookup = {}; // assignmentId -> questionId -> aq object
const subLookup = {}; // assignmentId -> studentId -> submission object

function insertNotif(userId, title, content, type, createdAt, isRead) {
  notifRows.push(`(${notifIdSeq++}, ${userId}, ${q(title)}, ${q(content)}, ${q(type)}, ${isRead ? 1 : 0}, ${q(fmt(createdAt))})`);
}

for (const asg of assignments) {
  const tc = tcById[asg.tcId];
  const teacher = staff.find(s => s.id === tc.teacherId);
  const total = round1(asg.items.reduce((s, it) => s + it[1], 0));
  const publishedAt = asg.publishedAt ? D(asg.publishedAt) : null;
  const createdAt = publishedAt ? new Date(publishedAt.getTime() - 10 * 60000) : new Date(D(asg.start).getTime() - 86400000);
  assignmentRows.push(`(${asg.id}, ${asg.tcId}, ${q(asg.title)}, ${q(asg.desc)}, ${q(asg.start)}, ${q(asg.deadline)}, ${asg.allowLate}, ${asg.penalty}, ${f1(total)}, 0, ${q(asg.status)}, ${tc.teacherId}, ${q(fmt(createdAt))}, ${publishedAt ? q(fmt(publishedAt)) : 'NULL'})`);

  aqLookup[asg.id] = {};
  asg.items.forEach(([qid, score], idx) => {
    const qq = qById[qid];
    const kp = kpById[qq.kp];
    const aqId = aqIdSeq++;
    const aq = { id: aqId, qid, type: qq.type, score, stem: qq.stem, options: qq.options, answer: qq.answer, analysis: qq.analysis, kpName: kp.name, sort: idx + 1 };
    aqLookup[asg.id][qid] = aq;
    aqRows.push(`(${aqId}, ${asg.id}, ${qid}, ${q(qq.type)}, ${qq.kp}, ${q(kp.name)}, ${qq.diff}, ${q(qq.stem)}, ${q(qq.options)}, ${q(qq.answer)}, ${q(qq.analysis)}, ${qq.language ? q(qq.language) : 'NULL'}, ${f1(score)}, ${idx + 1})`);
  });

  // 发布通知（仅进行中的作业，避免历史数据通知过多）
  if (asg.status === 'PUBLISHED') {
    for (const sid of tc.studentIds) {
      insertNotif(sid, `新作业发布：《${asg.title}》`,
        `课程「${courses.find(c => c.id === tc.courseId).name}」发布了新作业，截止时间 ${asg.deadline.slice(0, 16)}，共 ${asg.items.length} 题，满分 ${total} 分。`,
        'ASSIGNMENT', publishedAt, publishedAt < D('2026-12-19 00:00:00'));
    }
  }

  const startMs = D(asg.start).getTime();
  const deadlineMs = D(asg.deadline).getTime();

  const handleSubmission = (sid, mode) => {
    // mode: 'GRADED' | 'SUBMITTED' | 'DRAFT'
    const student = studentById[sid];
    const ability = abilityOf(sid);
    const lateFlag = mode === 'GRADED' && asg.plan.late.includes(sid);
    let submittedAt = null;
    let gradedAt = null;

    if (mode === 'DRAFT') {
      submittedAt = null;
    } else if (lateFlag) {
      submittedAt = daytime(new Date(Math.min(deadlineMs + randInt(2, 36) * 3600000, NOW.getTime() - 86400000)));
    } else {
      // 在「开始时间之后 ~ min(截止时间, 当前时间-1小时)」之间随机分布，避免进行中的作业扎堆在同一时刻
      const endMs = Math.min(deadlineMs, NOW.getTime() - 3600000);
      const fraction = 0.08 + rng() * 0.84;
      submittedAt = daytime(new Date(startMs + Math.floor((endMs - startMs) * fraction)));
      if (submittedAt.getTime() > NOW.getTime() - 3600000) submittedAt = new Date(NOW.getTime() - 3600000);
    }
    if (mode === 'GRADED') {
      const cap = NOW.getTime() - 30 * 60000;
      gradedAt = daytime(new Date(Math.min(submittedAt.getTime() + (randInt(6, 40) * 3600000), cap)));
      if (gradedAt.getTime() <= submittedAt.getTime()) gradedAt = new Date(submittedAt.getTime() + 1800000);
    }

    const sub = { id: subIdSeq++, assignmentId: asg.id, studentId: sid, status: mode };
    subLookup[asg.id] = subLookup[asg.id] || {};
    subLookup[asg.id][sid] = sub;

    let objSum = 0, subjSum = 0;
    const answers = [];
    for (const [qid, maxScore] of asg.items) {
      const aq = aqLookup[asg.id][qid];
      let answerText = null, isCorrect = null, score = 0, graded = 0, comment = null;
      if (mode === 'DRAFT') {
        // 草稿：仅部分题目有内容，未判分
        if (rng() < 0.7) {
          if (['SINGLE', 'JUDGE', 'MULTIPLE'].includes(aq.type)) {
            answerText = randomObjAnswer({ type: aq.type, options: aq.options, answer: aq.answer }, 0.6);
          } else if (rng() < 0.4) {
            answerText = subjectiveSample[qid] ? subjectiveSample[qid].slice(0, Math.floor(subjectiveSample[qid].length * 0.5)) : '（作答思路整理中）';
          }
        }
      } else if (['SINGLE', 'JUDGE', 'MULTIPLE'].includes(aq.type)) {
        answerText = randomObjAnswer({ type: aq.type, options: aq.options, answer: aq.answer }, ability);
        const sc = objectiveScore(aq.type, aq.answer, answerText, maxScore);
        score = sc;
        objSum = round1(objSum + sc);
        isCorrect = objectiveCorrect(aq.type, aq.answer, answerText) ? 1 : 0;
        graded = 1;
      } else {
        answerText = subjectiveSample[qid] || '（略）';
        if (mode === 'GRADED') {
          const ratio = Math.max(0.4, Math.min(1, ability + (rng() - 0.5) * 0.25));
          score = Math.min(maxScore, Math.round(maxScore * ratio * 10) / 10);
          subjSum = round1(subjSum + score);
          graded = 1;
          comment = subjectiveComments(ratio, rng());
        } else {
          score = 0;
          graded = 0;
        }
      }
      answers.push({ aq, answerText, isCorrect, score, graded, comment });
    }
    sub.objectiveScore = objSum;
    sub.subjectiveScore = mode === 'GRADED' ? subjSum : 0;
    sub.rawScore = round1(sub.objectiveScore + sub.subjectiveScore);
    sub.isLate = lateFlag ? 1 : 0;
    sub.totalScore = mode === 'DRAFT' ? 0 : penalty(sub.rawScore, lateFlag, asg.penalty);
    sub.submittedAt = submittedAt;
    sub.gradedAt = mode === 'GRADED' ? gradedAt : null;

    let teacherComment = null;
    if (mode === 'GRADED') {
      const rate = sub.totalScore / total;
      if (rate >= 0.9) teacherComment = rng() < 0.5 ? '完成质量很高，思路严谨，继续保持！' : '整体表现优秀，细节把控到位。';
      else if (rate >= 0.75) teacherComment = '整体完成度不错，注意简答题的要点表述。';
      else if (rate >= 0.6) teacherComment = '基础知识掌握尚可，主观题和综合题需要加强。';
      else teacherComment = '本次得分偏低，请结合错题本复习相关知识点，有问题及时交流。';
    }

    subRows.push(`(${sub.id}, ${asg.id}, ${sid}, ${q(mode)}, ${f1(sub.objectiveScore)}, ${f1(sub.subjectiveScore)}, ${f1(sub.totalScore)}, ${f1(sub.rawScore)}, ${sub.isLate}, ${submittedAt ? q(fmt(submittedAt)) : 'NULL'}, ${mode === 'GRADED' ? teacher.id : 'NULL'}, ${gradedAt ? q(fmt(gradedAt)) : 'NULL'}, ${teacherComment ? q(teacherComment) : 'NULL'}, ${mode === 'DRAFT' ? q(fmt(new Date(Math.min(startMs + 86400000, NOW.getTime() - 86400000)))) : q(fmt(submittedAt))}, ${mode === 'DRAFT' ? q(fmt(new Date(Math.min(startMs + 2 * 86400000, NOW.getTime() - 43200000)))) : q(fmt(gradedAt || submittedAt))})`);

    for (const a of answers) {
      ansRows.push(`(${ansIdSeq++}, ${sub.id}, ${a.aq.id}, ${q(a.answerText)}, ${a.isCorrect === null ? 'NULL' : a.isCorrect}, ${f1(a.score)}, ${a.graded}, ${a.comment ? q(a.comment) : 'NULL'})`);
    }

    if (mode === 'GRADED') {
      logRows.push(`(${logIdSeq++}, ${sub.id}, ${teacher.id}, ${q(teacher.realName)}, 'MANUAL', NULL, ${f1(sub.totalScore)}, ${q(lateFlag ? '教师批改完成（迟交已按规则扣分）' : '教师批改完成')}, ${q(fmt(gradedAt))})`);
    }
  };

  if (asg.status === 'DRAFT') continue;
  for (const sid of asg.plan.graded) handleSubmission(sid, 'GRADED');
  for (const sid of asg.plan.pending) handleSubmission(sid, 'SUBMITTED');
  for (const sid of asg.plan.draft) handleSubmission(sid, 'DRAFT');
}

// 批改完成通知
for (const sub of Object.values(subLookup).flatMap(m => Object.values(m))) {
  if (sub.status !== 'GRADED') continue;
  const asg = assignments.find(x => x.id === sub.assignmentId);
  const total = round1(asg.items.reduce((s, it) => s + it[1], 0));
  insertNotif(sub.studentId, `作业批改完成：《${asg.title}》`,
    `本次得分 ${sub.totalScore} / ${total} 分${sub.isLate ? '（已按迟交规则扣分）' : ''}，快去看看评语吧。`,
    'GRADE', sub.gradedAt, sub.gradedAt < D('2026-12-15 00:00:00'));
}

// ---------- 申诉种子数据 ----------
// 1) 待处理：演示学生 2023010101 对 A2 简答题（Q14）的评分提出复核
const sub101A2 = subLookup[2][101];
const aq101Q14 = aqLookup[2][14];
const appeal101Time = D('2026-12-03 09:10:00');
appealRows.push(`(${appealIdSeq++}, ${sub101A2.id}, 101, ${aq101Q14.id}, ${q('老师您好，第 4 题简答题我写了快速排序的分治思想和平均复杂度，但只得了部分分。我认为我的划分过程描述是完整的，能否帮忙复核一下评分标准？')}, 'PENDING', NULL, NULL, NULL, NULL, ${q(fmt(appeal101Time))})`);
insertNotif(2, `新的成绩复核申请：《${assignments[1].title}》`,
  '学生 林嘉诚 对一道主观题的评分提出复核申请，请及时处理。', 'APPEAL', appeal101Time, false);

// 2) 已驳回：学生 103 对 A1 简答题（Q14）的申诉
const sub103A1 = subLookup[1][103];
const aq103Q14 = aqLookup[1][14];
const appeal103Time = D('2026-10-18 10:00:00');
const appeal103Handle = D('2026-10-19 15:20:00');
appealRows.push(`(${appealIdSeq++}, ${sub103A1.id}, 103, ${aq103Q14.id}, ${q('简答题我写了快排的平均时间复杂度，认为应当给满分。')}, 'REJECTED', ${q('评分标准要求同时说明最坏时间复杂度及其出现条件，原评分无误。')}, NULL, 2, ${q(fmt(appeal103Handle))}, ${q(fmt(appeal103Time))})`);
insertNotif(103, `成绩复核结果：《${assignments[0].title}》`,
  '本次复核申请未通过。教师意见：评分标准要求同时说明最坏时间复杂度及其出现条件，原评分无误。', 'APPEAL_RESULT', appeal103Handle, true);

// ---------- 输出 SQL ----------
line('-- 10. 作业');
line('INSERT INTO assignment(id, teach_class_id, title, description, start_time, deadline, allow_late, late_penalty, total_score, shuffle_questions, status, created_by, created_at, published_at) VALUES');
line(assignmentRows.join(',\n') + ';');
line();
line('-- 11. 作业题目快照');
line('INSERT INTO assignment_question(id, assignment_id, question_id, type, knowledge_point_id, knowledge_point_name, difficulty, stem, options_json, answer, analysis, language, score, sort_order) VALUES');
line(aqRows.join(',\n') + ';');
line();
line('-- 12. 学生提交记录');
line('INSERT INTO submission(id, assignment_id, student_id, status, objective_score, subjective_score, total_score, raw_score, is_late, submitted_at, graded_by, graded_at, teacher_comment, created_at, updated_at) VALUES');
line(subRows.join(',\n') + ';');
line();
line('-- 13. 作答明细');
line('INSERT INTO submission_answer(id, submission_id, assignment_question_id, answer_text, is_correct, score, graded, comment) VALUES');
line(ansRows.join(',\n') + ';');
line();
line('-- 14. 成绩变更日志');
line('INSERT INTO grade_log(id, submission_id, operator_id, operator_name, change_type, old_score, new_score, reason, created_at) VALUES');
line(logRows.join(',\n') + ';');
line();
line('-- 15. 成绩复核申诉');
line('INSERT INTO appeal(id, submission_id, student_id, question_id, reason, status, reply, adjust_score, handled_by, handled_at, created_at) VALUES');
line(appealRows.join(',\n') + ';');
line();
line('-- 16. 站内通知');
line('INSERT INTO notification(id, user_id, title, content, type, is_read, created_at) VALUES');
line(notifRows.join(',\n') + ';');
line();

const target = path.join(__dirname, 'data.sql');
fs.writeFileSync(target, out.join('\n'), 'utf8');
console.log(`Generated ${target}`);
console.log(`users=${staff.length + students.length}, questions=${questions.length}, assignments=${assignments.length}, submissions=${subRows.length}, answers=${ansRows.length}, logs=${logRows.length}, appeals=${appealRows.length}, notifications=${notifRows.length}`);
console.log(`PWD_HASH=${PWD}`);