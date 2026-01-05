import Types.{Bit, Digit, Even, NoParity, Odd, One, Parity, Pixel, Str, Zero}

import scala.annotation.targetName
import scala.collection.immutable
import scala.math.*
import scala.math.Numeric


object Decoder {
  // TODO 1.1
  def toBit(s: Char): Bit = {
    s match {
      case '0' => Zero
      case '1' => One
    }
  }

  def toBit(s: Int): Bit = {
    s match {
      case 0 => Zero
      case 1 => One
    }

  }

  // TODO 1.2

  def complement(c: Bit): Bit = {
    c match {
      case Zero => One
      case One => Zero
    }
  }

  // TODO 1.3
  private val LStrings: List[String] = List("0001101", "0011001", "0010011", "0111101", "0100011",
    "0110001", "0101111", "0111011", "0110111", "0001011")

  private def complementList(bits: List[Bit]): List[Bit] = bits.map(complement)

  private def reverseBitList(bits: List[Bit]): List[Bit] = bits.reverse

  private def stringToBitList(s: String): List[Bit] = {
    s.map {
      case '0' => Zero
      case '1' => One
    }.toList
  }

  val leftOddList: List[List[Bit]] = LStrings.map(stringToBitList)
  val rightList: List[List[Bit]] = leftOddList.map(complementList)
  val leftEvenList: List[List[Bit]] = rightList.map(reverseBitList)

  
  // TODO 1.4
  def group[A](l: List[A]): List[List[A]] = {
    if (l.isEmpty) List()
    else {
      val (currentGroup, rest) = l.span(_ == l.head)
      currentGroup :: group(rest)
    }
  }
  
  // TODO 1.5
  def runLength[A](l: List[A]): List[(Int, A)] = {
    l match {
    case Nil => Nil
    case head :: tail =>
      val (group, rest) = l.span(_ == head)
      (group.length, head) :: runLength(rest)
    }
  }

  case class RatioInt(n: Int, d: Int) extends Ordered[RatioInt] {
    require(d != 0, "Denominator cannot be zero")
    private val gcd = BigInt(n).gcd(BigInt(d)).toInt
    private val a = n / gcd // numărător
    val b: Int = d / gcd // numitor

    override def toString: String = s"$a/$b"

    def abs: RatioInt = RatioInt(math.abs(a), math.abs(b))

    override def equals(obj: Any): Boolean = obj match {
      case that: RatioInt => this.a.abs == that.a.abs &&
        this.b.abs == that.b.abs &&
        this.a.sign * this.b.sign == that.a.sign * that.b.sign
      case _ => false
    }

    // TODO 2.1
    @targetName("-")
    def -(other: RatioInt): RatioInt = RatioInt(a * other.b - b * other.a, b * other.b)

    @targetName("+")
    def +(other: RatioInt): RatioInt = RatioInt(a * other.b + b * other.a, b * other.b)

    @targetName("*")
    def *(other: RatioInt): RatioInt = RatioInt(a * other.a, b * other.b)

    @targetName("/")
    def /(other: RatioInt): RatioInt = RatioInt(a * other.b, b * other.a)

    // TODO 2.2
    def compare(other: RatioInt): Int = (a.toLong * other.b - b.toLong * other.a).sign.toInt
  }
  
  // TODO 3.1
  def scaleToOne[A](l: List[(Int, A)]): List[(RatioInt, A)] = {
    val total = l.map { case (count, _) => count }.sum

    l.map {
      case (count, elem) => (RatioInt(count, total), elem)
    }
  }

  // TODO 3.2
  def scaledRunLength(l: List[(Int, Bit)]): (Bit, List[RatioInt]) = {
    val (_, firstBit) = l.head
    val totalLength = l.map { case (count, _) => count }.sum
    val scaledSegments = l.map { case (count, _) => RatioInt(count, totalLength) }

    (firstBit, scaledSegments)
  }
  
  // TODO 3.3
  def toParities(s: Str): List[Parity] = {
    s.map{
      case 'L' => Odd
      case 'G' => Even
      case _ => NoParity
    }
  }

  
  // TODO 3.4
  private val PStrings: List[Str] = List(
    "LLLLLL".toList, "LLGLGG".toList, "LLGGLG".toList, "LLGGGL".toList, "LGLLGG".toList,
    "LGGLLG".toList, "LGGGLL".toList, "LGLGLG".toList, "LGLGGL".toList, "LGGLGL".toList
  )

  val leftParityList: List[List[Parity]] = PStrings.map(toParities)

  // TODO 3.5
  private type SRL = (Bit, List[RatioInt])
  val leftOddSRL:  List[SRL] = leftOddList.map(runLength).map(scaledRunLength)
  val leftEvenSRL:  List[SRL] = leftEvenList.map(runLength).map(scaledRunLength)
  val rightSRL:  List[SRL] = rightList.map(runLength).map(scaledRunLength)

  // TODO 4.1
  def distance(l1: SRL, l2: SRL): RatioInt = {
    val (bit1, ratios1) = l1
    val (bit2, ratios2) = l2


    if (bit1 != bit2) {
      RatioInt(100, 1)
    } else {
      val dist = ratios1.zip(ratios2)
        .map { case (a, b) => (a - b).abs }
        .foldLeft(RatioInt(0, 1))(_ + _)
      dist
    }
  }


  // TODO 4.2
  def bestMatch(SRL_Codes: List[SRL], digitCode: SRL): (RatioInt, Digit) = {
    SRL_Codes.zipWithIndex
      .map { case (code, digit) => (distance(code, digitCode), digit) }
      .minBy { case (dist, _) => dist }
  }
  
  // TODO 4.3
  def bestLeft(digitCode: SRL): (Parity, Digit) = {
    val bestOdd = bestMatch(leftOddSRL, digitCode)
    val bestEven = bestMatch(leftEvenSRL, digitCode)

    val (oddRatio, oddReturn) = bestOdd
    val (evenRatio, evenReturn) = bestEven

    if (oddRatio < evenRatio) {
      (Odd, oddReturn)
    } else {
      (Even, evenReturn)
    }
  }

  // TODO 4.4
  def bestRight(digitCode: SRL): (Parity, Digit) = {
    val bestRight = bestMatch(rightSRL, digitCode)

    val (_, returnRight) = bestRight

    (NoParity, returnRight)
  }

    private def chunkWith[A](f: List[A] => (List[A], List[A]))(l: List[A]): List[List[A]] = {
      l match {
        case Nil => Nil
        case _ =>
          val (h, t) = f(l)
          h :: chunkWith(f)(t)
      }
    }

    def chunksOf[A](n: Int)(l: List[A]): List[List[A]] =
      chunkWith((l: List[A]) => l.splitAt(n))(l)

  // TODO 4.5
    def findLast12Digits(rle:  List[(Int, Bit)]): List[(Parity, Digit)] = {
      val first = rle.slice(3,27)
      val last = rle.slice(32,56)

      def digGet(f : (digitCode: SRL) => (Parity,Digit))(l: List[(Int, Bit)]) : List[(Parity, Digit)] = {
        l.grouped(4).toList.map(block => f(scaledRunLength(block)))
      }
      digGet(bestLeft)(first) ::: digGet(bestRight)(last)
    }

  // TODO 4.6
  def firstDigit(l: List[(Parity, Digit)]): Option[Digit] = {
    val firstSix = l.take(6)

    val combination = firstSix.map {
      case (Odd, _) => "L"
      case (Even, _) => "G"
      case (NoParity, _) => "R"
    }.mkString

    val parityTable = Map(
      "LLLLLL" -> 0,
      "LLGLGG" -> 1,
      "LLGGLG" -> 2,
      "LLGGGL" -> 3,
      "LGLLGG" -> 4,
      "LGGLLG" -> 5,
      "LGGGLL" -> 6,
      "LGLGLG" -> 7,
      "LGLGGL" -> 8,
      "LGGLGL" -> 9
    )

    parityTable.get(combination)
  }

  // TODO 4.7
  def checkDigit(l: List[Digit]): Digit = {
    val weights = List(1, 3, 1, 3, 1, 3, 1, 3, 1, 3, 1, 3)
    val weightedSum = l.zip(weights).map { case (digit, weight) => digit * weight }.sum

    val checkDigit = (10 - (weightedSum % 10)) % 10

    checkDigit
  }
  
  // TODO 4.8
  def verifyCode(code: List[(Parity, Digit)]): Option[String] = {
    if (code == null)
      ()
    if (code.length == 13) {

    } else {
      ()
    }

    val digitString = code.map { case (_, digit) => digit.toString }.mkString("")
    val (paritate,primulelement) = code.head
    val (first, second) = code.splitAt(1)
    val verificare = firstDigit(second)

    if (verificare.contains(primulelement)) {

    } else {
      ()
    }

    val(par,ultimulel) = code.last

    val l: List[Digit] = code.map { case (_, digit) => digit }

    val verif = checkDigit(l)

    if(verif == ultimulel) {

    } else {
      ()
    }

    Some(digitString)
  }
  
  // TODO 4.9
  def solve(rle:  List[(Int, Bit)]): Option[String] = {
    val result: List[(Parity, Digit)] = findLast12Digits(rle)
    val verificare = firstDigit(result)

    if (verificare.isEmpty)
      Some("Doesn't exist")
    else {
      val ver = verificare.get
      val newCode = (NoParity, ver) :: result
      verifyCode(newCode)
    }
  }
  
  def checkRow(row: List[Pixel]): List[List[(Int, Bit)]] = {
    val rle = runLength(row)

    def condition(sl: List[(Int, Pixel)]): Boolean = {
      if (sl.isEmpty) false
      else if (sl.size < 59) false
      else sl.head._2 == 1 &&
        sl.head._1 == sl.drop(2).head._1 &&
        sl.drop(56).head._1 == sl.drop(58).head._1
    }

    rle.sliding(59, 1)
      .filter(condition)
      .toList
      .map(_.map(pair => (pair._1, toBit(pair._2))))
  }
}


